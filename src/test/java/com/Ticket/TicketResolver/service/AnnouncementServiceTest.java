package com.Ticket.TicketResolver.service;

import com.Ticket.TicketResolver.dto.AnnouncementRequest;
import com.Ticket.TicketResolver.entity.Announcement;
import com.Ticket.TicketResolver.entity.User;
import com.Ticket.TicketResolver.exception.ResourceNotFoundException;
import com.Ticket.TicketResolver.repository.AnnouncementRepository;
import org.junit.jupiter.api.Test;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AnnouncementServiceTest {
    @Test
    void createsAnnouncementWithAdminOwnerAndPublishedState() {
        AnnouncementRepository repository = mock(AnnouncementRepository.class);
        AnnouncementService service = new AnnouncementService(repository);
        AnnouncementRequest request = new AnnouncementRequest();
        request.setTitle("  Maintenance  ");
        request.setContent("  Planned maintenance  ");
        request.setPublished(true);
        User admin = new User();

        when(repository.save(any(Announcement.class))).thenAnswer(invocation -> invocation.getArgument(0));
        Announcement created = service.create(request, admin);

        assertEquals("Maintenance", created.getTitle());
        assertEquals("Planned maintenance", created.getContent());
        assertTrue(created.isPublished());
        assertSame(admin, created.getCreatedBy());
    }

    @Test
    void updateRejectsUnknownAnnouncementId() {
        AnnouncementRepository repository = mock(AnnouncementRepository.class);
        AnnouncementService service = new AnnouncementService(repository);
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.update(id, new AnnouncementRequest()));
    }
}
