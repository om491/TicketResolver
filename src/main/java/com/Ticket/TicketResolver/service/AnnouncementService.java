package com.Ticket.TicketResolver.service;

import com.Ticket.TicketResolver.dto.AnnouncementRequest;
import com.Ticket.TicketResolver.entity.Announcement;
import com.Ticket.TicketResolver.entity.User;
import com.Ticket.TicketResolver.exception.ResourceNotFoundException;
import com.Ticket.TicketResolver.repository.AnnouncementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

@Service
public class AnnouncementService {
    private final AnnouncementRepository announcements;

    public AnnouncementService(AnnouncementRepository announcements) { this.announcements = announcements; }

    public List<Announcement> published() { return announcements.findByPublishedTrueOrderByUpdatedAtDesc(); }
    public List<Announcement> all() { return announcements.findAllByOrderByUpdatedAtDesc(); }
    public Announcement get(UUID id) {
        return announcements.findWithOwnerById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Announcement not found"));
    }

    @Transactional
    public Announcement create(AnnouncementRequest request, User admin) {
        Announcement announcement = new Announcement();
        announcement.setTitle(request.getTitle().trim());
        announcement.setContent(request.getContent().trim());
        announcement.setPublished(request.isPublished());
        announcement.setCreatedBy(admin);
        return announcements.save(announcement);
    }

    @Transactional
    public Announcement update(UUID id, AnnouncementRequest request) {
        Announcement announcement = announcements.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Announcement not found"));
        announcement.setTitle(request.getTitle().trim());
        announcement.setContent(request.getContent().trim());
        announcement.setPublished(request.isPublished());
        return announcements.save(announcement);
    }

    @Transactional
    public void delete(UUID id) {
        Announcement announcement = announcements.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Announcement not found"));
        announcements.delete(announcement);
    }
}
