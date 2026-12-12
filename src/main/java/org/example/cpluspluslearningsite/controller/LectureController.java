package org.example.cpluspluslearningsite.controller;

import lombok.RequiredArgsConstructor;
import org.example.cpluspluslearningsite.entity.Course;
import org.example.cpluspluslearningsite.entity.Comment;
import org.example.cpluspluslearningsite.repository.CommentRepository;
import org.example.cpluspluslearningsite.repository.UserRepository;
import java.time.LocalDateTime;
import org.example.cpluspluslearningsite.entity.Lesson;
import org.example.cpluspluslearningsite.entity.LessonQuestion;
import org.example.cpluspluslearningsite.entity.Topic;
import org.example.cpluspluslearningsite.repository.ExerciseRepository;
import org.example.cpluspluslearningsite.repository.LessonQuestionRepository;
import org.example.cpluspluslearningsite.repository.LessonRepository;
import org.example.cpluspluslearningsite.repository.TopicRepository;
import org.example.cpluspluslearningsite.repository.UserProgressRepository;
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
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Controller
@RequestMapping("/lectures")
@RequiredArgsConstructor
public class LectureController {

    private static final int MAX_ANSWER_LENGTH = 200;

    private final CommentRepository commentRepository;
    private final UserRepository userRepository;
    private final TopicRepository topicRepository;
    private final LessonRepository lessonRepository;
    private final LessonQuestionRepository questionRepository;
    private final ExerciseRepository exerciseRepository;
    private final UserProgressRepository progressRepository;

    @GetMapping
    public String catalog(Principal principal, Model model) {
        Map<Course, List<Topic>> courses = new LinkedHashMap<>();
        for (Topic topic : topicRepository.findAllByOrderByCourseIdAscOrderIndexAscIdAsc()) {
            courses.computeIfAbsent(topic.getCourse(), course -> new ArrayList<>()).add(topic);
        }
        model.addAttribute("courses", courses);
        model.addAttribute("completedIds", completedIds(principal));
        return "lectures/catalog";
    }

    @GetMapping("/{id}")
    public String lecture(@PathVariable Long id, Principal principal, Model model) {
        Lesson lesson = lessonRepository.findWithContentsById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        List<Lesson> syllabus = lessonRepository.findByTopicIdOrderByOrderIndexAscIdAsc(lesson.getTopic().getId());
        List<Long> lessonIds = syllabus.stream().map(Lesson::getId).toList();
        int position = lessonIds.indexOf(id);
        if (position > 0) {
            model.addAttribute("previous", syllabus.get(position - 1));
        }
        if (position >= 0 && position + 1 < syllabus.size()) {
            model.addAttribute("next", syllabus.get(position + 1));
        }

        Set<Long> completedIds = completedIds(principal);
        model.addAttribute("lectureComments", commentRepository.findByLessonIdOrderByCreatedAtAsc(id));
        model.addAttribute("lesson", lesson);
        model.addAttribute("syllabus", syllabus);
        model.addAttribute("questionPrompt", questionRepository.findById(id)
                .map(LessonQuestion::getPrompt).orElse(null));
        model.addAttribute("exercises", exerciseRepository.findByLessonIdOrderByOrderIndexAsc(id));
        model.addAttribute("completed", completedIds.contains(id));
        model.addAttribute("completedIds", completedIds);
        model.addAttribute("signedIn", principal != null);
        model.addAttribute("maxAnswerLength", MAX_ANSWER_LENGTH);
        return "lectures/detail";
    }

    @PostMapping("/{id}/comments")
    public String addLectureComment(@PathVariable Long id, @RequestParam(defaultValue = "") String content,
                                    Principal principal, RedirectAttributes redirect) {
        Lesson lesson = lessonRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (principal == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        String value = content.strip();
        if (value.isEmpty() || value.length() > 2000) {
            redirect.addFlashAttribute("commentError", "Комментарий должен содержать от 1 до 2000 символов.");
        } else {
            var user = userRepository.findByUsername(principal.getName())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
            commentRepository.save(Comment.builder().user(user).lesson(lesson)
                    .content(value).createdAt(LocalDateTime.now()).build());
            redirect.addFlashAttribute("commentSuccess", "Комментарий опубликован.");
        }
        return "redirect:/lectures/" + id + "#lecture-comments";
    }

    @PostMapping("/{id}/check")
    public String check(@PathVariable Long id, @RequestParam(defaultValue = "") String answer,
                        RedirectAttributes redirect) {
        LessonQuestion question = questionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        String normalized = answer.strip();
        boolean correct = false;
        String feedback;
        if (normalized.isEmpty() || answer.length() > MAX_ANSWER_LENGTH) {
            feedback = "Введите ответ длиной от 1 до " + MAX_ANSWER_LENGTH + " символов.";
        } else if (normalized.equals(question.getExpectedAnswer())) {
            correct = true;
            feedback = question.getExplanation();
        } else {
            feedback = "Ответ пока не совпадает. Проследите выполнение примера и попробуйте ещё раз.";
        }

        redirect.addAttribute("id", id);
        redirect.addFlashAttribute("feedback", feedback);
        redirect.addFlashAttribute("correct", correct);
        if (answer.length() <= MAX_ANSWER_LENGTH) {
            redirect.addFlashAttribute("answer", answer);
        }
        return "redirect:/lectures/{id}#self-check";
    }

    @PostMapping("/{id}/complete")
    public String complete(@PathVariable Long id, Principal principal, RedirectAttributes redirect) {
        if (!lessonRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        progressRepository.markCompleted(principal.getName(), id);
        redirect.addAttribute("id", id);
        return "redirect:/lectures/{id}#progress";
    }

    private Set<Long> completedIds(Principal principal) {
        return principal == null ? Set.of() : new HashSet<>(progressRepository.findCompletedLessonIds(principal.getName()));
    }
}
