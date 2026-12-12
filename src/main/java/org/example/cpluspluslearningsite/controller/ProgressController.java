package org.example.cpluspluslearningsite.controller;

import lombok.RequiredArgsConstructor;
import org.example.cpluspluslearningsite.repository.SubmissionRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.security.Principal;

@Controller
@RequiredArgsConstructor
public class ProgressController {

    private final SubmissionRepository submissionRepository;

    @GetMapping("/progress")
    public String progress(Principal principal, Model model) {
        var progress = submissionRepository.findExerciseProgress(principal.getName());
        long total = progress.getTotal();
        long solved = progress.getSolved();

        model.addAttribute("total", total);
        model.addAttribute("solved", solved);
        model.addAttribute("percent", total == 0 ? 0 : Math.round(solved * 100.0 / total));
        return "progress";
    }
}
