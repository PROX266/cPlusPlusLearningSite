package org.example.cpluspluslearningsite.controller;

import lombok.RequiredArgsConstructor;
import org.example.cpluspluslearningsite.entity.Submission;
import org.example.cpluspluslearningsite.entity.User;
import org.example.cpluspluslearningsite.repository.CommentRepository;
import org.example.cpluspluslearningsite.repository.SubmissionRepository;
import org.example.cpluspluslearningsite.repository.UserRepository;
import org.example.cpluspluslearningsite.repository.CourseRepository;
import org.example.cpluspluslearningsite.repository.TopicRepository;
import org.example.cpluspluslearningsite.repository.LessonRepository;
import org.example.cpluspluslearningsite.repository.ExerciseRepository;
import org.example.cpluspluslearningsite.repository.CategoryRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final CourseRepository courseRepository;
    private final TopicRepository topicRepository;
    private final LessonRepository lessonRepository;
    private final ExerciseRepository exerciseRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final SubmissionRepository submissionRepository;
    private final CommentRepository commentRepository;

    @GetMapping
    public String adminDashboard(
            @RequestParam(value = "query", required = false) String query,
            @RequestParam(value = "tab", defaultValue = "users") String tab,
            Model model) {

        List<Submission> recentSubmissions = submissionRepository.findAll(Sort.by(Sort.Direction.DESC, "submittedAt"));
        long successCount = recentSubmissions.stream()
                .filter(s -> "SUCCESS".equals(s.getStatus()))
                .count();

        // Логика поиска пользователей:
        List<User> users;
        if (query != null && !query.trim().isEmpty()) {
            String trimmedQuery = query.trim();
            Long userId = null;
            try {
                // Если ввели число, то ищем и по ID тоже
                userId = Long.parseLong(trimmedQuery);
            } catch (NumberFormatException ignored) {
                // Не число — значит ищем только по нику
            }
            users = userRepository.searchByIdOrUsername(userId, trimmedQuery);
        } else {
            users = userRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"));
        }

        model.addAttribute("tab", java.util.Set.of("users","courses","topics","lessons","exercises","categories","comments","submissions").contains(tab) ? tab : "users");
        model.addAttribute("courses", courseRepository.findAll());
        model.addAttribute("topics", topicRepository.findAll());
        model.addAttribute("lessons", lessonRepository.findAll());
        model.addAttribute("exercises", exerciseRepository.findAll());
        model.addAttribute("categories", categoryRepository.findAll());
        model.addAttribute("users", users);
        model.addAttribute("searchQuery", query); // возвращаем в строку поиска то, что ввел админ
        model.addAttribute("submissions", recentSubmissions);
        model.addAttribute("comments", commentRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt")));

        // Сводка
        model.addAttribute("totalUsers", userRepository.count());
        model.addAttribute("totalSubmissions", submissionRepository.count());
        model.addAttribute("totalComments", commentRepository.count());
        model.addAttribute("successCount", successCount);

        return "admin";
    }
}