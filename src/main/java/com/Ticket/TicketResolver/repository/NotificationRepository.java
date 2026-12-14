package com.Ticket.TicketResolver.repository;

import com.Ticket.TicketResolver.entity.Notification;
import com.Ticket.TicketResolver.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    List<Notification> findByRecipientOrderByCreatedAtDesc(User recipient);
    long countByRecipientAndUnreadTrue(User recipient);
}
