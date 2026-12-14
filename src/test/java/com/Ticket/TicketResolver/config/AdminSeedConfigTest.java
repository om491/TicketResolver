package com.Ticket.TicketResolver.config;

import com.Ticket.TicketResolver.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class AdminSeedConfigTest {
    @Mock private UserRepository users;
    @Mock private PasswordEncoder passwordEncoder;

    @Test
    void skipsSeedingWhenBothCredentialsAreUnset() throws Exception {
        new AdminSeedConfig().seedAdmin(users, passwordEncoder, " ", "")
            .run(new DefaultApplicationArguments(new String[0]));

        verifyNoInteractions(users, passwordEncoder);
    }

    @Test
    void rejectsPartiallyConfiguredCredentialsWithoutIncludingPasswordInError() {
        String password = "test-only-password";
        IllegalStateException error = assertThrows(IllegalStateException.class,
            () -> new AdminSeedConfig().seedAdmin(users, passwordEncoder, "", password)
                .run(new DefaultApplicationArguments(new String[0])));

        assertFalse(error.getMessage().contains(password));
        verifyNoInteractions(users, passwordEncoder);
    }
}
