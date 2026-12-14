package com.Ticket.TicketResolver.service;

import com.Ticket.TicketResolver.entity.Notification;
import com.Ticket.TicketResolver.entity.User;
import com.Ticket.TicketResolver.enums.Role;
import com.Ticket.TicketResolver.repository.NotificationRepository;
import com.Ticket.TicketResolver.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

@Service
public class NotificationService {
    private final NotificationRepository notifications;
    private final UserRepository users;

    public NotificationService(NotificationRepository notifications, UserRepository users) {
        this.notifications = notifications;
        this.users = users;
    }

    @Transactional
    public void notifyUser(User recipient, String message, UUID ticketId) {
        Notification notification = new Notification();
        notification.setRecipient(recipient);
        notification.setMessage(message);
        notification.setTicketId(ticketId);
        notifications.save(notification);
    }

    @Transactional
    public void notifyAdmins(String message, UUID ticketId) {
        for (User admin : users.findByRoleOrderByFullNameAsc(Role.ADMIN)) notifyUser(admin, message, ticketId);
    }

    public List<Notification> forUser(User user) { return notifications.findByRecipientOrderByCreatedAtDesc(user); }
    public long unreadCount(User user) { return notifications.countByRecipientAndUnreadTrue(user); }

    @Transactional
    public void markAllRead(User user) {
        for (Notification notification : forUser(user)) {
            if (notification.isUnread()) {
                notification.setUnread(false);
                notifications.save(notification);
            }
        }
    }
}
