package org.example.cpluspluslearningsite.сontroller;

import lombok.RequiredArgsConstructor;
import org.example.cpluspluslearningsite.entity.Lesson;
import org.example.cpluspluslearningsite.entity.Topic;
import org.example.cpluspluslearningsite.repository.TopicRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Comparator;
import java.util.List;

@Controller
@RequiredArgsConstructor
public class TopicController {

    private final TopicRepository topicRepository;

    /**
     * Страница темы курса: теория, примеры кода и переход к практическим заданиям.
     * URL: /topic/{id}
     */
    @GetMapping("/topic/{id}")
    public String topicDetail(@PathVariable Long id, Model model) {
        Topic topic = topicRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Тема не найдена: " + id));

        List<Lesson> lessons = topic.getLessons().stream()
                .sorted(Comparator.comparing(Lesson::getOrderIndex))
                .toList();

        int exercisesCount = lessons.stream()
                .mapToInt(lesson -> lesson.getExercises().size())
                .sum();

        model.addAttribute("topic", topic);
        model.addAttribute("lessons", lessons);
        model.addAttribute("lessonsCount", lessons.size());
        model.addAttribute("exercisesCount", exercisesCount);

        return "topic-detail";
    }
}
