package org.example.cpluspluslearningsite.controller;

import lombok.RequiredArgsConstructor;
import org.example.cpluspluslearningsite.entity.Comment;
import org.example.cpluspluslearningsite.repository.CommentRepository;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.example.cpluspluslearningsite.entity.Exercise;
import org.example.cpluspluslearningsite.entity.Submission;
import org.example.cpluspluslearningsite.repository.ExerciseRepository;
import org.example.cpluspluslearningsite.repository.SubmissionRepository;
import org.example.cpluspluslearningsite.repository.UserRepository;
import org.example.cpluspluslearningsite.service.CppJudge;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDateTime;

@Controller
@RequestMapping("/exercises")
@RequiredArgsConstructor
public class ExerciseController {
    private static final int MAX_CODE_LENGTH = 16_000;

    private static final String DEFAULT_CODE = """
            #include <iostream>

            int main() {
                // Напишите решение здесь.
                return 0;
            }
            """;

    private final ExerciseRepository exerciseRepository;
    private final SubmissionRepository submissionRepository;
    private final UserRepository userRepository;
    private final CppJudge judge;
    private final CommentRepository comments;

    @GetMapping
    public String exercises(Model model) {
        model.addAttribute("exercises", exerciseRepository.findAllByOrderByOrderIndexAscIdAsc());
        return "exercises/catalog";
    }

    @GetMapping("/{id}")
    public String exercise(@PathVariable Long id, Principal principal, Model model) {
        Exercise exercise = findExercise(id);
        model.addAttribute("exercise", exercise);
        model.addAttribute("signedIn", principal != null);
        boolean canReadComments = principal != null && userRepository.findByUsername(principal.getName())
                .map(u -> submissionRepository.existsByUserIdAndExerciseId(u.getId(), id)).orElse(false);
        model.addAttribute("canReadComments", canReadComments);
        model.addAttribute("comments", canReadComments ? comments.findByExerciseIdOrderByCreatedAtAsc(id) : java.util.List.of());
        model.addAttribute("hasTests", !exercise.getTestCases().isEmpty());
        model.addAttribute("maxCodeLength", MAX_CODE_LENGTH);
        model.addAttribute("samples", exercise.getTestCases().stream()
                .filter(test -> !Boolean.TRUE.equals(test.getIsHidden()))
                .map(test -> new Sample(test.getInputData(), test.getExpectedOutput()))
                .toList());
        if (!model.containsAttribute("code")) {
            model.addAttribute("code", starterCode(exercise));
        }
        return "exercises/detail";
    }

    @GetMapping("/{id}/solve")
    public String solve(@PathVariable Long id, RedirectAttributes redirect) {
        if (!exerciseRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        redirect.addAttribute("id", id);
        return "redirect:/exercises/{id}#editor";
    }

    @PostMapping("/{id}/submit")
    public String submit(@PathVariable Long id, @RequestParam(defaultValue = "") String code,
                         Principal principal, RedirectAttributes redirect) {
        Exercise exercise = findExercise(id);
        redirect.addAttribute("id", id);

        if (code.isBlank() || code.length() > MAX_CODE_LENGTH || code.indexOf('\0') >= 0) {
            redirect.addFlashAttribute("codeError", "Введите корректный код длиной до " + MAX_CODE_LENGTH + " символов.");
            return "redirect:/exercises/{id}#editor";
        }

        CppJudge.Result result = judge.check(code, exercise.getTestCases());
        if (result.status() != CppJudge.Status.UNAVAILABLE) {
            var user = userRepository.findByUsername(principal.getName())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
            submissionRepository.save(Submission.builder()
                    .user(user)
                    .exercise(exercise)
                    .submittedCode(code)
                    .status(result.status().name())
                    .compilerOutput(result.message())
                    .submittedAt(LocalDateTime.now())
                    .build());
        }

        redirect.addFlashAttribute("code", code);
        redirect.addFlashAttribute("result", result);
        return "redirect:/exercises/{id}#result";
    }

    @PostMapping("/{id}/comments")
    public String addComment(@PathVariable Long id, @RequestParam String content, Principal principal,
                             RedirectAttributes redirect) {
        Exercise exercise = findExercise(id);
        var user = userRepository.findByUsername(principal.getName()).orElseThrow();
        if (!submissionRepository.existsByUserIdAndExerciseId(user.getId(), id))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        String value = content.strip();
        if (value.isEmpty() || value.length() > 2000) {
            redirect.addFlashAttribute("commentError", "Комментарий должен содержать от 1 до 2000 символов.");
        } else {
            comments.save(Comment.builder().user(user).exercise(exercise).content(value)
                    .createdAt(LocalDateTime.now()).build());
        }
        return "redirect:/exercises/" + id + "#comments";
    }

    private Exercise findExercise(Long id) {
        return exerciseRepository.findWithTestsById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private String starterCode(Exercise exercise) {
        String starter = exercise.getStarterCode();
        return starter == null || starter.isBlank() ? DEFAULT_CODE : starter;
    }

    public record Sample(String input, String output) {
    }
}
