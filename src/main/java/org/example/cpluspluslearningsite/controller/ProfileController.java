package org.example.cpluspluslearningsite.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import lombok.RequiredArgsConstructor;
import org.example.cpluspluslearningsite.entity.User;
import org.example.cpluspluslearningsite.repository.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.security.Principal;
import java.util.Locale;

@Controller
@RequestMapping("/profile")
@RequiredArgsConstructor
public class ProfileController {
    private final UserRepository users;
    private final SubmissionRepository submissions;
    private final PasswordEncoder encoder;
    private final UserDetailsService details;

    @GetMapping
    public String profile(Principal principal, Model model) {
        User user = current(principal);
        if (!model.containsAttribute("form")) {
            ProfileForm form = new ProfileForm();
            form.setUsername(user.getUsername());
            form.setEmail(user.getEmail());
            model.addAttribute("form", form);
        }
        if (!model.containsAttribute("passwordForm")) model.addAttribute("passwordForm", new PasswordForm());
        var progress = submissions.findExerciseProgress(user.getUsername());
        model.addAttribute("user", user);
        model.addAttribute("total", progress.getTotal());
        model.addAttribute("solved", progress.getSolved());
        model.addAttribute("percent", progress.getTotal() == 0 ? 0 : Math.round(progress.getSolved() * 100.0 / progress.getTotal()));
        model.addAttribute("attempts", submissions.findTop30ByUserIdOrderBySubmittedAtDesc(user.getId()));
        return "account/profile";
    }

    @PostMapping
    public String update(@Valid @ModelAttribute("form") ProfileForm form, BindingResult errors,
                         Principal principal, Model model, RedirectAttributes redirect,
                         HttpServletRequest request, HttpServletResponse response) {
        User user = current(principal);
        if (!user.getUsername().equals(form.getUsername()) && users.existsByUsername(form.getUsername()))
            errors.rejectValue("username", "taken", "Логин уже занят.");
        String email = form.getEmail() == null ? "" : form.getEmail().strip().toLowerCase(Locale.ROOT);
        if (!user.getEmail().equalsIgnoreCase(email) && users.existsByEmailIgnoreCase(email))
            errors.rejectValue("email", "taken", "Почта уже используется.");
        if (errors.hasErrors()) { model.addAttribute("formError", "Проверьте выделенные поля и исправьте ошибки."); return profile(principal, model); }
        user.setUsername(form.getUsername());
        user.setEmail(email);
        try { users.saveAndFlush(user); }
        catch (DataIntegrityViolationException ex) {
            errors.reject("duplicate", "Логин или почта уже заняты.");
            model.addAttribute("formError", "Не удалось сохранить данные профиля.");
            return profile(principal, model);
        }
        refreshAuthentication(user, request, response);
        redirect.addFlashAttribute("saved", "Данные профиля обновлены.");
        return "redirect:/profile";
    }

    @PostMapping("/password")
    public String changePassword(@Valid @ModelAttribute("passwordForm") PasswordForm form,
                                 BindingResult errors, Principal principal, Model model,
                                 RedirectAttributes redirect) {
        User user = current(principal);
        if (form.getCurrentPassword() == null || !encoder.matches(form.getCurrentPassword(), user.getPasswordHash()))
            errors.rejectValue("currentPassword", "incorrect", "Неверный текущий пароль.");
        if (form.getNewPassword() != null && !form.getNewPassword().equals(form.getConfirmation()))
            errors.rejectValue("confirmation", "mismatch", "Пароли не совпадают.");
        if (errors.hasErrors()) {
            model.addAttribute("passwordErrors", true);
            model.addAttribute("formError", "Не удалось изменить пароль. Проверьте поля.");
            return profile(principal, model);
        }
        user.setPasswordHash(encoder.encode(form.getNewPassword()));
        users.saveAndFlush(user);
        redirect.addFlashAttribute("saved", "Пароль успешно изменён.");
        return "redirect:/profile";
    }

    private void refreshAuthentication(User user, HttpServletRequest request, HttpServletResponse response) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        var updated = new UsernamePasswordAuthenticationToken(details.loadUserByUsername(user.getUsername()),
                auth.getCredentials(), auth.getAuthorities());
        updated.setDetails(auth.getDetails());
        SecurityContextHolder.getContext().setAuthentication(updated);
        new HttpSessionSecurityContextRepository().saveContext(SecurityContextHolder.getContext(), request, response);
    }

    private User current(Principal principal) {
        return users.findByUsername(principal.getName()).orElseThrow();
    }

    @Getter @Setter
    public static class ProfileForm {
        @NotBlank @Pattern(regexp="[A-Za-z0-9_]{3,30}", message="От 3 до 30 латинских букв, цифр или _.")
        private String username;
        @NotBlank @Email @Size(max=100)
        private String email;

    }
    @Getter @Setter
    public static class PasswordForm {
        @NotBlank(message="Введите текущий пароль.")
        private String currentPassword;
        @NotBlank(message="Введите новый пароль.")
        @Size(min=8, max=72, message="Новый пароль должен содержать от 8 до 72 символов.")
        private String newPassword;
        @NotBlank(message="Повторите новый пароль.")
        private String confirmation;
    }
}
