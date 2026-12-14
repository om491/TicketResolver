package com.Ticket.TicketResolver.repository;

import com.Ticket.TicketResolver.entity.TicketHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import com.Ticket.TicketResolver.entity.User;
import java.util.UUID;
import java.util.List;
public interface TicketHistoryRepository extends JpaRepository<TicketHistory, UUID> {
    List<TicketHistory> findByTicket_IdOrderByChangedAtDesc(UUID ticketId);
    @EntityGraph(attributePaths = "ticket")
    List<TicketHistory> findTop8ByTicket_CreatedByOrderByChangedAtDesc(User owner);
}
