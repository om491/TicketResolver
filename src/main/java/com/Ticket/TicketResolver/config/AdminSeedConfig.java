package com.Ticket.TicketResolver.config;

import com.Ticket.TicketResolver.entity.User;
import com.Ticket.TicketResolver.enums.Role;
import com.Ticket.TicketResolver.repository.UserRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.Locale;

@Configuration
public class AdminSeedConfig {
    @Bean
    ApplicationRunner seedAdmin(UserRepository users, PasswordEncoder passwordEncoder,
                                @org.springframework.beans.factory.annotation.Value("${ADMIN_EMAIL:}") String adminEmail,
                                @org.springframework.beans.factory.annotation.Value("${ADMIN_PASSWORD:}") String adminPassword) {
        return arguments -> {
            String email = adminEmail.trim();
            if (email.isBlank() && adminPassword.isBlank()) return;
            if (email.isBlank() || adminPassword.isBlank()) {
                throw new IllegalStateException("Both ADMIN_EMAIL and ADMIN_PASSWORD must be configured to seed an administrator.");
            }
            String normalizedEmail = email.toLowerCase(Locale.ROOT);
            if (users.existsByEmailIgnoreCase(normalizedEmail)) return;

            User admin = new User();
            admin.setFullName("System Administrator");
            admin.setEmail(normalizedEmail);
            admin.setMobileNumber("N/A");
            admin.setCompanyName("ERP ServiceDesk");
            admin.setDepartment("IT");
            admin.setPassword(passwordEncoder.encode(adminPassword));
            admin.setRole(Role.ADMIN);
            users.save(admin);
        };
    }
}
