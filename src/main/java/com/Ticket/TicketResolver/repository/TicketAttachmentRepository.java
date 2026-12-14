package com.Ticket.TicketResolver.repository;

import com.Ticket.TicketResolver.entity.TicketAttachment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
import java.util.List;
import java.util.Optional;

public interface TicketAttachmentRepository extends JpaRepository<TicketAttachment, UUID> {
    List<TicketAttachment> findByTicket_IdOrderByCreatedAtAsc(UUID ticketId);
    @EntityGraph(attributePaths = {"ticket", "ticket.createdBy"})
    Optional<TicketAttachment> findWithTicketAndOwnerById(UUID id);
}
