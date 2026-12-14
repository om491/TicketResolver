package com.Ticket.TicketResolver.service;

import com.Ticket.TicketResolver.dto.TicketRequest;
import com.Ticket.TicketResolver.entity.Ticket;
import com.Ticket.TicketResolver.enums.TicketStatus;
import com.Ticket.TicketResolver.enums.TicketType;
import com.Ticket.TicketResolver.exception.BadRequestException;
import com.Ticket.TicketResolver.repository.*;
import com.Ticket.TicketResolver.storage.FileStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TicketServiceTest {
    private TicketRepository tickets;
    private TicketHistoryRepository histories;
    private TicketAssignmentRepository assignments;
    private TicketAttachmentRepository attachments;
    private NotificationService notifications;
    private TicketService service;

    @BeforeEach
    void setUp() {
        tickets = mock(TicketRepository.class);
        histories = mock(TicketHistoryRepository.class);
        assignments = mock(TicketAssignmentRepository.class);
        attachments = mock(TicketAttachmentRepository.class);
        notifications = mock(NotificationService.class);
        service = new TicketService(tickets, histories, assignments, attachments, notifications, mock(FileStorageService.class));
    }

    @Test
    void rejectsInvalidStatusTransitionBeforePersisting() {
        UUID id = UUID.randomUUID();
        Ticket ticket = new Ticket();
        ticket.setStatus(TicketStatus.PENDING);
        when(tickets.findWithOwnerById(id)).thenReturn(Optional.of(ticket));

        assertThrows(BadRequestException.class,
            () -> service.updateStatus(id, TicketStatus.IN_PROGRESS, "Start", "admin@example.com"));

        verify(tickets, never()).save(any());
        verify(histories, never()).save(any());
    }

    @Test
    void requiresRejectionReason() {
        assertThrows(BadRequestException.class,
            () -> service.reject(UUID.randomUUID(), "  ", "admin@example.com"));
        verify(tickets, never()).findWithOwnerById(any());
    }

    @Test
    void rejectsPastPreferredTimelineBeforeSavingTicket() {
        TicketRequest request = new TicketRequest();
        request.setTicketType(TicketType.SPECIFIC_TIMELINE);
        request.setExpectedResolutionDate(LocalDateTime.now().minusDays(1));

        assertThrows(BadRequestException.class,
            () -> service.create(request, null, new com.Ticket.TicketResolver.entity.User()));

        verify(tickets, never()).save(any());
    }

    @Test
    void resolvesOnlyAnInProgressTicketAndStoresHistory() {
        UUID id = UUID.randomUUID();
        Ticket ticket = new Ticket();
        ticket.setStatus(TicketStatus.IN_PROGRESS);
        when(tickets.findWithOwnerById(id)).thenReturn(Optional.of(ticket));
        when(tickets.save(ticket)).thenReturn(ticket);

        Ticket resolved = service.updateStatus(id, TicketStatus.RESOLVED, "Access restored", "admin@example.com");

        assertEquals(TicketStatus.RESOLVED, resolved.getStatus());
        assertEquals("Access restored", resolved.getResolutionMessage());
        verify(histories).save(any());
    }
}
