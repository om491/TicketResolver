package com.Ticket.TicketResolver.repository;

import com.Ticket.TicketResolver.entity.Ticket;
import com.Ticket.TicketResolver.entity.User;
import com.Ticket.TicketResolver.enums.Role;
import com.Ticket.TicketResolver.enums.TicketStatus;
import com.Ticket.TicketResolver.enums.TicketType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class TicketRepositoryTest {
    @Autowired private TicketRepository tickets;
    @Autowired private UserRepository users;

    @Test
    void paginatesAndFiltersByOwnerAndStatus() {
        User owner = user("client@example.com");
        User other = user("other@example.com");
        tickets.save(ticket(owner, "first", TicketStatus.PENDING));
        tickets.save(ticket(owner, "second", TicketStatus.RESOLVED));
        tickets.save(ticket(other, "private", TicketStatus.PENDING));

        var firstPage = tickets.searchClientPage(owner, null, null,
            PageRequest.of(0, 1, Sort.by(Sort.Direction.ASC, "subject")));
        var pendingOnly = tickets.searchClientPage(owner, null, TicketStatus.PENDING, PageRequest.of(0, 10));

        assertEquals(2, firstPage.getTotalElements());
        assertEquals(1, firstPage.getContent().size());
        assertEquals(2, firstPage.getTotalPages());
        assertEquals(1, pendingOnly.getTotalElements());
        assertTrue(pendingOnly.getContent().stream().allMatch(ticket -> ticket.getCreatedBy().getId().equals(owner.getId())));
    }

    private User user(String email) {
        User user = new User();
        user.setFullName("Test Client");
        user.setEmail(email);
        user.setMobileNumber("1234567890");
        user.setPassword("hash");
        user.setRole(Role.CLIENT);
        return users.save(user);
    }

    private Ticket ticket(User owner, String subject, TicketStatus status) {
        Ticket ticket = new Ticket();
        ticket.setTicketNumber(UUID.randomUUID().toString());
        ticket.setSubject(subject);
        ticket.setDescription("Description");
        ticket.setSection("IT");
        ticket.setTicketType(TicketType.TEAM_DECIDED_TIMELINE);
        ticket.setStatus(status);
        ticket.setCreatedBy(owner);
        return ticket;
    }
}
