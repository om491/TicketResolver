package com.Ticket.TicketResolver.controller;

import com.Ticket.TicketResolver.dto.TicketRequest;
import com.Ticket.TicketResolver.entity.User;
import com.Ticket.TicketResolver.enums.TicketStatus;
import com.Ticket.TicketResolver.enums.TicketType;
import com.Ticket.TicketResolver.repository.TicketRepository;
import com.Ticket.TicketResolver.service.NotificationService;
import com.Ticket.TicketResolver.service.AnnouncementService;
import com.Ticket.TicketResolver.service.TicketService;
import com.Ticket.TicketResolver.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.List;

@Controller
public class DashboardController {
    private final UserService users;
    private final TicketService tickets;
    private final TicketRepository ticketRepository;
    private final NotificationService notifications;
    private final AnnouncementService announcements;

    public DashboardController(UserService users, TicketService tickets, TicketRepository ticketRepository,
                               NotificationService notifications, AnnouncementService announcements) {
        this.users = users;
        this.tickets = tickets;
        this.ticketRepository = ticketRepository;
        this.notifications = notifications;
        this.announcements = announcements;
    }

    @GetMapping("/client/dashboard")
    public String clientDashboard(Authentication authentication, Model model) {
        User user = users.findByEmail(authentication.getName());
        model.addAttribute("user", user);
        model.addAttribute("tickets", tickets.recentForClient(user));
        long totalTickets = ticketRepository.countByCreatedBy(user);
        model.addAttribute("totalTickets", totalTickets);
        long openTickets = ticketRepository.countByCreatedByAndStatusIn(user,
            List.of(TicketStatus.PENDING, TicketStatus.ACCEPTED, TicketStatus.ASSIGNED));
        model.addAttribute("openTickets", openTickets);
        model.addAttribute("openShare", percentage(openTickets, totalTickets));
        model.addAttribute("acceptedTickets", ticketRepository.countByCreatedByAndStatus(user, TicketStatus.ACCEPTED));
        long progressTickets = ticketRepository.countByCreatedByAndStatus(user, TicketStatus.IN_PROGRESS);
        long resolvedTickets = ticketRepository.countByCreatedByAndStatus(user, TicketStatus.RESOLVED);
        model.addAttribute("progressTickets", progressTickets);
        model.addAttribute("progressShare", percentage(progressTickets, totalTickets));
        model.addAttribute("resolvedTickets", resolvedTickets);
        model.addAttribute("resolvedShare", percentage(resolvedTickets, totalTickets));
        model.addAttribute("closedTickets", ticketRepository.countByCreatedByAndStatus(user, TicketStatus.CLOSED));
        TicketRequest ticketRequest = new TicketRequest();
        ticketRequest.setReportingUser(user.getFullName());
        ticketRequest.setContactDetail(user.getMobileNumber());
        model.addAttribute("ticket", ticketRequest);
        model.addAttribute("ticketTypes", TicketType.values());
        model.addAttribute("availableSections", tickets.availableSections(user));
        model.addAttribute("notifications", notifications.forUser(user));
        model.addAttribute("unreadCount", notifications.unreadCount(user));
        model.addAttribute("announcements", announcements.published());
        model.addAttribute("recentActivity", tickets.recentHistoryForClient(user));
        return "client/dashboard";
    }

    private static int percentage(long count, long total) {
        return total == 0 ? 0 : (int) Math.round(count * 100.0 / total);
    }

    @GetMapping("/admin/dashboard")
    public String adminDashboard(Authentication authentication, Model model) {
        User admin = users.findByEmail(authentication.getName());
        model.addAttribute("user", admin);
        model.addAttribute("totalTickets", ticketRepository.count());
        model.addAttribute("pendingTickets", ticketRepository.countByStatus(TicketStatus.PENDING));
        model.addAttribute("acceptedTickets", ticketRepository.countByStatus(TicketStatus.ACCEPTED));
        model.addAttribute("assignedTickets", ticketRepository.countByStatus(TicketStatus.ASSIGNED));
        model.addAttribute("progressTickets", ticketRepository.countByStatus(TicketStatus.IN_PROGRESS));
        model.addAttribute("resolvedTickets", ticketRepository.countByStatus(TicketStatus.RESOLVED));
        model.addAttribute("rejectedTickets", ticketRepository.countByStatus(TicketStatus.REJECTED));
        model.addAttribute("tickets", tickets.recent());
        model.addAttribute("clients", users.clients());
        model.addAttribute("unreadCount", notifications.unreadCount(admin));
        model.addAttribute("notifications", notifications.forUser(admin));
        model.addAttribute("announcements", announcements.published());
        return "admin/dashboard";
    }
}
