package com.Ticket.TicketResolver.controller;

import com.Ticket.TicketResolver.dto.ClientRegistrationRequest;
import com.Ticket.TicketResolver.entity.User;
import com.Ticket.TicketResolver.exception.BadRequestException;
import com.Ticket.TicketResolver.repository.UserRepository;
import com.Ticket.TicketResolver.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.Instant;
import java.util.UUID;

@Controller
public class AuthController {
    private final UserService users;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(UserService users, UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/")
    public String home() { return "index"; }

    @GetMapping("/client/register")
    public String registration(Model model) {
        model.addAttribute("registration", new ClientRegistrationRequest());
        return "auth/client-register";
    }

    @PostMapping("/client/register")
    public String register(@Valid @ModelAttribute("registration") ClientRegistrationRequest registration,
                           BindingResult bindingResult, RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) return "auth/client-register";
        try {
            users.registerClient(registration);
            redirectAttributes.addFlashAttribute("success", "Registration successful. Please sign in.");
            return "redirect:/client/login";
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/client/register";
        }
    }

    @GetMapping("/client/login")
    public String clientLogin(@RequestParam(required = false) String error, Model model) {
        model.addAttribute("loginType", "client");
        if (error != null) model.addAttribute("error", "Invalid email or password");
        return "auth/client-login";
    }

    @GetMapping("/admin/login")
    public String adminLogin(@RequestParam(required = false) String error, Model model) {
        model.addAttribute("loginType", "admin");
        if (error != null) model.addAttribute("error", "Invalid email or password");
        return "auth/admin-login";
    }

    @GetMapping("/forgot-password")
    public String forgot() { return "auth/forgot-password"; }

    @PostMapping("/forgot-password")
    public String createReset(@RequestParam String email, RedirectAttributes redirectAttributes) {
        userRepository.findByEmailIgnoreCase(email).ifPresent(user -> {
            user.setResetToken(UUID.randomUUID().toString());
            user.setResetTokenExpiresAt(Instant.now().plusSeconds(3600));
            userRepository.save(user);
            redirectAttributes.addFlashAttribute("resetToken", user.getResetToken());
        });
        redirectAttributes.addFlashAttribute("message",
            "If the account exists, a reset link can be used below.");
        return "redirect:/forgot-password";
    }

    @GetMapping("/reset-password")
    public String resetPage(@RequestParam(required = false) String token, Model model) {
        model.addAttribute("token", token);
        return "auth/reset-password";
    }

    @PostMapping("/reset-password")
    public String reset(@RequestParam String token, @RequestParam String password,
                        @RequestParam String confirmPassword, RedirectAttributes redirectAttributes) {
        if (!password.equals(confirmPassword) || password.length() < 8) {
            redirectAttributes.addFlashAttribute("error", "Passwords must match and contain at least 8 characters.");
            return "redirect:/reset-password?token=" + token;
        }
        User user = userRepository.findAll().stream()
            .filter(candidate -> token.equals(candidate.getResetToken()))
            .findFirst().orElse(null);
        if (user == null || user.getResetTokenExpiresAt() == null ||
            user.getResetTokenExpiresAt().isBefore(Instant.now())) {
            redirectAttributes.addFlashAttribute("error", "Reset link is invalid or expired.");
            return "redirect:/reset-password";
        }
        user.setPassword(passwordEncoder.encode(password));
        user.setResetToken(null);
        user.setResetTokenExpiresAt(null);
        userRepository.save(user);
        redirectAttributes.addFlashAttribute("success", "Password reset successful.");
        return "redirect:/client/login";
    }

    @GetMapping("/access-denied")
    public String denied() { return "errors/403"; }
}
