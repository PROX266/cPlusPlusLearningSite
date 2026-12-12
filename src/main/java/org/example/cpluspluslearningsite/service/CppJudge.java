package org.example.cpluspluslearningsite.service;

import org.example.cpluspluslearningsite.entity.TestCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

@Service
public class CppJudge {
    private static final Logger LOG = LoggerFactory.getLogger(CppJudge.class);
    private static final int MAX_BINARY = 2 * 1024 * 1024;
    private static final int MAX_OUTPUT = 16 * 1024;
    private static final int MAX_DIAGNOSTICS = 8 * 1024;

    private static final String COMPILE = """
            set -eu
            cat > /work/main.cpp
            timeout -s KILL 12s g++ -std=c++20 -O2 /work/main.cpp -o /work/solution
            exec cat /work/solution
            """;

    private static final String RUN = """
            set -eu
            dd bs="$1" count=1 iflag=fullblock of=/work/solution status=none
            chmod 700 /work/solution
            status=0
            timeout -s KILL 2s /work/solution || status=$?
            case "$status" in
                0) exit 0 ;;
                124|137) exit 124 ;;
                *) exit 1 ;;
            esac
            """;

    private final String image;
    private final Semaphore slots = new Semaphore(2);

    public CppJudge(@Value("${cpp.judge.image:cppmaster-judge:local}") String image) {
        this.image = image;
    }

    public Result check(String code, List<TestCase> tests) {
        if (tests.isEmpty()) {
            return new Result(Status.UNAVAILABLE, "Для задания пока нет тестов.");
        }
        if (!slots.tryAcquire()) {
            return new Result(Status.UNAVAILABLE, "Сервис занят. Повторите проверку чуть позже.");
        }

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Execution compiled = container(executor, COMPILE, List.of(), code.getBytes(StandardCharsets.UTF_8), MAX_BINARY, 24);
            if (compiled.timedOut() || compiled.isKilled()) {
                return new Result(Status.TIME_LIMIT, "Компиляция превысила лимит времени.");
            }
            if (compiled.exitCode() != 0) {
                return new Result(Status.COMPILE_ERROR, display(compiled.stderr(), MAX_DIAGNOSTICS));
            }
            if (compiled.stdout().length > MAX_BINARY) {
                return new Result(Status.COMPILE_ERROR, "Скомпилированный файл превышает допустимый размер.");
            }

            for (int i = 0; i < tests.size(); i++) {
                TestCase test = tests.get(i);
                byte[] input = testInput(test.getInputData()).getBytes(StandardCharsets.UTF_8);
                byte[] payload = new byte[compiled.stdout().length + input.length];
                System.arraycopy(compiled.stdout(), 0, payload, 0, compiled.stdout().length);
                System.arraycopy(input, 0, payload, compiled.stdout().length, input.length);

                Execution run = container(executor, RUN, List.of(Integer.toString(compiled.stdout().length)), payload, MAX_OUTPUT, 12);
                String testLabel = label(test, i + 1);
                if (run.stdout().length > MAX_OUTPUT) {
                    return new Result(Status.OUTPUT_LIMIT, testLabel + ": превышен лимит вывода.");
                }
                if (run.timedOut() || run.isKilled()) {
                    return new Result(Status.TIME_LIMIT, testLabel + ": программа превысила лимит времени или памяти.");
                }
                if (run.exitCode() != 0) {
                    return new Result(Status.RUNTIME_ERROR, testLabel + ": программа завершилась с ошибкой.");
                }
                String actual = display(run.stdout(), MAX_OUTPUT);
                if (!normalize(actual).equals(normalize(test.getExpectedOutput()))) {
                    String message = testLabel + ": вывод отличается от ожидаемого.";
                    if (!Boolean.TRUE.equals(test.getIsHidden())) {
                        message += "\n\nОжидалось:\n" + test.getExpectedOutput() + "\n\nПолучено:\n"
                                + (actual.isBlank() ? "(пустой вывод)" : actual);
                    }
                    return new Result(Status.WRONG_ANSWER, message);
                }
            }

            return new Result(Status.SUCCESS, "Пройдено тестов: " + tests.size() + " из " + tests.size() + ".");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return new Result(Status.UNAVAILABLE, "Проверка прервана. Попробуйте ещё раз.");
        } catch (IOException | ExecutionException exception) {
            LOG.warn("C++ judge container unavailable", exception);
            return new Result(Status.UNAVAILABLE, "Проверка сейчас недоступна. Попробуйте позже.");
        } finally {
            slots.release();
        }
    }

    private Execution container(ExecutorService executor, String script, List<String> arguments,
                                byte[] input, int outputLimit, int seconds)
            throws IOException, InterruptedException, ExecutionException {
        String name = "cppmaster-judge-" + UUID.randomUUID();
        List<String> command = new ArrayList<>(List.of(
                "docker", "run", "--rm", "--interactive", "--pull=never", "--name", name,
                "--network=none", "--ipc=none", "--read-only", "--cap-drop=ALL",
                "--security-opt=no-new-privileges", "--user=65534:65534",
                "--memory=384m", "--memory-swap=384m", "--cpus=1", "--pids-limit=32",
                "--ulimit=core=0:0", "--ulimit=fsize=33554432:33554432", "--log-driver=none",
                "--tmpfs=/work:rw,exec,nosuid,nodev,size=32m,mode=1777", "--workdir=/work",
                "--entrypoint=/usr/bin/env", image, "-i", "PATH=/usr/bin:/bin", "TMPDIR=/work",
                "/bin/sh", "-c", script, "judge"));
        command.addAll(arguments);

        Process process = new ProcessBuilder(command).start();
        boolean exited = false;
        try {
            var output = executor.submit(() -> read(process.getInputStream(), outputLimit));
            var errors = executor.submit(() -> read(process.getErrorStream(), MAX_DIAGNOSTICS));
            executor.submit(() -> {
                try (var stdin = process.getOutputStream()) {
                    stdin.write(input);
                } catch (IOException ignored) {
                    // A submission may exit before reading its entire input.
                }
            });

            if (!process.waitFor(seconds, TimeUnit.SECONDS)) {
                return new Execution(-1, new byte[0], new byte[0], true);
            }
            exited = true;
            int exitCode = process.exitValue();
            byte[] stdout = output.get(2, TimeUnit.SECONDS);
            byte[] stderr = errors.get(2, TimeUnit.SECONDS);
            if (exitCode == 125 || exitCode == 126 || exitCode == 127) {
                throw new IOException("Docker could not start the judge: " + display(stderr, 1000));
            }
            return new Execution(exitCode, stdout, stderr, false);
        } catch (TimeoutException exception) {
            return new Execution(-1, new byte[0], new byte[0], true);
        } finally {
            if (!exited) {
                process.destroyForcibly();
                removeContainer(name);
            }
        }
    }

    private void removeContainer(String name) {
        try {
            var cleanup = new ProcessBuilder("docker", "rm", "-f", name)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();
            if (!cleanup.waitFor(5, TimeUnit.SECONDS)) {
                cleanup.destroyForcibly();
            }
        } catch (IOException exception) {
            LOG.warn("Could not clean up judge container {}", name, exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    private static byte[] read(InputStream stream, int limit) throws IOException {
        try (stream) {
            byte[] result = stream.readNBytes(limit + 1);
            if (result.length > limit) {
                stream.transferTo(OutputStream.nullOutputStream());
            }
            return result;
        }
    }

    private static String label(TestCase test, int number) {
        return (Boolean.TRUE.equals(test.getIsHidden()) ? "Скрытый тест " : "Тест ") + number;
    }

    private static String normalize(String value) {
        return value.lines().map(String::stripTrailing).collect(Collectors.joining("\n")).stripTrailing();
    }

    private static String testInput(String value) {
        return value.isEmpty() || value.endsWith("\n") ? value : value + "\n";
    }

    private static String display(byte[] bytes, int limit) {
        return new String(bytes, 0, Math.min(bytes.length, limit), StandardCharsets.UTF_8).replace('\0', '\uFFFD');
    }

    public enum Status {
        SUCCESS("Решение принято"),
        WRONG_ANSWER("Неверный ответ"),
        COMPILE_ERROR("Ошибка компиляции"),
        RUNTIME_ERROR("Ошибка выполнения"),
        TIME_LIMIT("Превышен лимит"),
        OUTPUT_LIMIT("Слишком большой вывод"),
        UNAVAILABLE("Проверка недоступна");

        private final String title;

        Status(String title) {
            this.title = title;
        }

        public String getTitle() {
            return title;
        }
    }

    public record Result(Status status, String message) {
        public boolean isSuccess() {
            return status == Status.SUCCESS;
        }
    }

    private record Execution(int exitCode, byte[] stdout, byte[] stderr, boolean timedOut) {
        boolean isKilled() {
            return exitCode == 124 || exitCode == 137;
        }
    }
}
