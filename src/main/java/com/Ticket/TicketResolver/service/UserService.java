package com.Ticket.TicketResolver.service;

import com.Ticket.TicketResolver.dto.ClientRegistrationRequest;
import com.Ticket.TicketResolver.entity.User;
import com.Ticket.TicketResolver.enums.Role;
import com.Ticket.TicketResolver.exception.BadRequestException;
import com.Ticket.TicketResolver.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

@Service
public class UserService {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User registerClient(ClientRegistrationRequest request) {
        if (!request.getPassword().equals(request.getConfirmPassword()))
            throw new BadRequestException("Passwords do not match");
        if (users.existsByEmailIgnoreCase(request.getEmail()))
            throw new BadRequestException("An account already exists with this email");

        User user = new User();
        user.setFullName(request.getFullName().trim());
        user.setEmail(request.getEmail().trim().toLowerCase());
        user.setMobileNumber(request.getMobileNumber().trim());
        user.setCompanyName(request.getCompanyName().trim());
        user.setDepartment(request.getDepartment().trim());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(Role.CLIENT);
        return users.save(user);
    }

    public User findByEmail(String email) {
        return users.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new com.Ticket.TicketResolver.exception.ResourceNotFoundException("User not found"));
    }

    public List<User> clients() { return users.findByRoleOrderByFullNameAsc(Role.CLIENT); }

    @Transactional
    public void changePassword(User user, String currentPassword, String newPassword) {
        if (!passwordEncoder.matches(currentPassword, user.getPassword()))
            throw new BadRequestException("Current password is incorrect");
        if (newPassword.length() < 8)
            throw new BadRequestException("New password must be at least 8 characters");
        user.setPassword(passwordEncoder.encode(newPassword));
        users.save(user);
    }

    @Transactional
    public void setEnabled(UUID userId, boolean enabled) {
        User user = users.findById(userId).orElseThrow(() ->
            new com.Ticket.TicketResolver.exception.ResourceNotFoundException("User not found"));
        user.setEnabled(enabled);
        users.save(user);
    }
}
