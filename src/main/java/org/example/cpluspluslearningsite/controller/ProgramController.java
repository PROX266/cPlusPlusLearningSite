package org.example.cpluspluslearningsite.controller;

import lombok.RequiredArgsConstructor;
import org.example.cpluspluslearningsite.repository.TopicRepository;
import org.example.cpluspluslearningsite.repository.UserProgressRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.HashSet;
import java.util.Set;

@Controller
@RequiredArgsConstructor
public class ProgramController {

    private final TopicRepository topicRepository;
    private final UserProgressRepository progressRepository;

    @GetMapping("/program")
    public String program(Model model) {
        model.addAttribute("modules", topicRepository.findAllByOrderByOrderIndexAsc());
        return "program/catalog";
    }

    @GetMapping("/program/{id}")
    public String topic(@PathVariable Long id, Principal principal, Model model) {
        model.addAttribute("topic", topicRepository.findWithLessonsById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)));
        model.addAttribute("completedIds", principal == null
                ? Set.of()
                : new HashSet<>(progressRepository.findCompletedLessonIds(principal.getName())));
        return "program/topic";
    }
}
