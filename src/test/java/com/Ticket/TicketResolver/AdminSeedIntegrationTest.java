package com.Ticket.TicketResolver;

import com.Ticket.TicketResolver.entity.User;
import com.Ticket.TicketResolver.enums.Role;
import com.Ticket.TicketResolver.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Set;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AdminSeedIntegrationTest {
    private static final String ADMIN_EMAIL = "seeded-admin-" + UUID.randomUUID() + "@example.test";
    private static final String CONFIGURED_ADMIN_EMAIL = "  " + ADMIN_EMAIL.toUpperCase(Locale.ROOT) + " ";
    private static final String ADMIN_PASSWORD = UUID.randomUUID() + "A1!";
    private static final String DATABASE_NAME = "admin-seed-" + UUID.randomUUID().toString().replace("-", "");

    @Autowired private UserRepository users;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private AuthenticationManager authenticationManager;
    @Autowired private MockMvc mvc;
    @Autowired
    @Qualifier("seedAdmin")
    private ApplicationRunner seedAdmin;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("ADMIN_EMAIL", () -> CONFIGURED_ADMIN_EMAIL);
        registry.add("ADMIN_PASSWORD", () -> ADMIN_PASSWORD);
        registry.add("spring.datasource.url",
            () -> "jdbc:h2:mem:" + DATABASE_NAME + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1");
    }

    @Test
    void seedsAnIdempotentBcryptAdminThatCanAuthenticate() throws Exception {
        User admin = users.findByEmailIgnoreCase(ADMIN_EMAIL).orElseThrow();
        assertEquals(Role.ADMIN, admin.getRole());
        assertNotEquals(ADMIN_PASSWORD, admin.getPassword());
        assertTrue(passwordEncoder.matches(ADMIN_PASSWORD, admin.getPassword()));

        Authentication authentication = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(ADMIN_EMAIL, ADMIN_PASSWORD));
        assertTrue(authentication.isAuthenticated());
        assertEquals(Set.of("ROLE_ADMIN"), authentication.getAuthorities().stream()
            .map(authority -> authority.getAuthority())
            .collect(Collectors.toSet()));

        seedAdmin.run(new DefaultApplicationArguments(new String[0]));
        assertEquals(1, users.countByEmailIgnoreCase(ADMIN_EMAIL));

        mvc.perform(post("/login")
                .with(csrf())
                .param("username", ADMIN_EMAIL)
                .param("password", ADMIN_PASSWORD)
                .param("loginType", "admin"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/admin/dashboard"));
        mvc.perform(get("/admin/register")).andExpect(status().is3xxRedirection());
    }
}
