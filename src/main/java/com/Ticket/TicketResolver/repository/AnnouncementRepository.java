package com.Ticket.TicketResolver.repository;

import com.Ticket.TicketResolver.entity.Announcement;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AnnouncementRepository extends JpaRepository<Announcement, UUID> {
    @EntityGraph(attributePaths = "createdBy")
    List<Announcement> findByPublishedTrueOrderByUpdatedAtDesc();
    @EntityGraph(attributePaths = "createdBy")
    List<Announcement> findAllByOrderByUpdatedAtDesc();
    @EntityGraph(attributePaths = "createdBy")
    Optional<Announcement> findWithOwnerById(UUID id);
}
