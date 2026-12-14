package com.Ticket.TicketResolver.repository;

import com.Ticket.TicketResolver.entity.TicketAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
public interface TicketAssignmentRepository extends JpaRepository<TicketAssignment, UUID> {}
