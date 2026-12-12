package org.example.cpluspluslearningsite.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.example.cpluspluslearningsite.entity.User;
import org.example.cpluspluslearningsite.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.Locale;

@Controller
@RequiredArgsConstructor
public class AccountController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @GetMapping("/login")
    public String login(Principal principal) {
        return principal == null ? "account/login" : "redirect:/";
    }

    @GetMapping("/register")
    public String registration(Principal principal, Model model) {
        if (principal != null) {
            return "redirect:/";
        }
        model.addAttribute("registration", new Registration());
        return "account/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("registration") Registration registration,
                           BindingResult errors, Principal principal) {
        if (principal != null) {
            return "redirect:/";
        }
        if (errors.hasErrors()) {
            return "account/register";
        }

        String username = registration.getUsername();
        String email = registration.getEmail().strip().toLowerCase(Locale.ROOT);
        String password = registration.getPassword();
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            errors.rejectValue("password", "password.tooLong", "Используйте более короткий пароль.");
        }
        if (!password.equals(registration.getConfirmation())) {
            errors.rejectValue("confirmation", "password.mismatch", "Пароли не совпадают.");
        }
        if (userRepository.existsByUsername(username)) {
            errors.rejectValue("username", "username.taken", "Это имя пользователя уже занято.");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            errors.rejectValue("email", "email.taken", "Этот адрес уже используется.");
        }
        if (errors.hasErrors()) {
            return "account/register";
        }

        try {
            userRepository.saveAndFlush(User.builder()
                    .username(username)
                    .email(email)
                    .passwordHash(passwordEncoder.encode(password))
                    .role("ROLE_USER")
                    .createdAt(LocalDateTime.now())
                    .build());
        } catch (DataIntegrityViolationException exception) {
            errors.reject("registration.duplicate", "Имя пользователя или адрес уже используется.");
            return "account/register";
        }
        return "redirect:/login?registered";
    }

    @Getter
    @Setter
    public static class Registration {
        @NotBlank(message = "Введите имя пользователя.")
        @Pattern(regexp = "[A-Za-z0-9_]{3,30}", message = "Используйте от 3 до 30 латинских букв, цифр или знаков _.")
        private String username;

        @NotBlank(message = "Введите почту.")
        @Email(message = "Проверьте адрес электронной почты.")
        @Size(max = 100, message = "Адрес слишком длинный.")
        private String email;

        @NotBlank(message = "Введите пароль.")
        @Size(min = 8, max = 72, message = "Пароль должен содержать от 8 до 72 символов.")
        private String password;

        @NotBlank(message = "Повторите пароль.")
        private String confirmation;
    }
}
