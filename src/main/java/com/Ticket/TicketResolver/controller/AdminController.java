package com.Ticket.TicketResolver.controller;

import com.Ticket.TicketResolver.entity.Ticket;
import com.Ticket.TicketResolver.entity.TicketAttachment;
import com.Ticket.TicketResolver.entity.User;
import com.Ticket.TicketResolver.exception.BadRequestException;
import com.Ticket.TicketResolver.enums.TicketStatus;
import com.Ticket.TicketResolver.enums.TicketType;
import com.Ticket.TicketResolver.service.NotificationService;
import com.Ticket.TicketResolver.service.TicketService;
import com.Ticket.TicketResolver.service.UserService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.UUID;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final TicketService tickets;
    private final UserService users;
    private final NotificationService notifications;

    public AdminController(TicketService tickets, UserService users, NotificationService notifications) {
        this.tickets = tickets;
        this.users = users;
        this.notifications = notifications;
    }

    @GetMapping("/tickets")
    public String allTickets(@RequestParam(required = false) String query,
                             @RequestParam(required = false) TicketStatus status,
                             @RequestParam(required = false) String section,
                             @RequestParam(required = false) TicketType type,
                             @RequestParam(required = false) LocalDate from,
                             @RequestParam(required = false) LocalDate to,
                             @RequestParam(defaultValue = "0") int page,
                             @RequestParam(defaultValue = "10") int size,
                             @RequestParam(defaultValue = "createdAt") String sort,
                             @RequestParam(defaultValue = "desc") String direction,
                             Authentication authentication, Model model) {
        User admin = users.findByEmail(authentication.getName());
        var ticketPage = tickets.searchPage(query, status, section, type, from, to, page, size, sort, direction);
        model.addAttribute("user", admin);
        model.addAttribute("ticketPage", ticketPage);
        model.addAttribute("tickets", ticketPage.getContent());
        model.addAttribute("query", query);
        model.addAttribute("status", status);
        model.addAttribute("section", section);
        model.addAttribute("type", type);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("pageSize", size == 5 || size == 20 || size == 50 ? size : 10);
        model.addAttribute("sort", sort);
        model.addAttribute("direction", direction);
        model.addAttribute("statuses", TicketStatus.values());
        model.addAttribute("types", TicketType.values());
        model.addAttribute("unreadCount", notifications.unreadCount(admin));
        return "admin/all-tickets";
    }

    @GetMapping("/tickets/status/{status}")
    public String statusTickets(@PathVariable TicketStatus status, Authentication authentication, Model model) {
        return "redirect:/admin/tickets?status=" + status.name();
    }

    @GetMapping("/tickets/{id}")
    public String ticketDetails(@PathVariable UUID id, Authentication authentication, Model model) {
        User admin = users.findByEmail(authentication.getName());
        Ticket ticket = tickets.getById(id);
        model.addAttribute("user", admin);
        model.addAttribute("ticket", ticket);
        model.addAttribute("attachments", tickets.attachmentsFor(ticket));
        model.addAttribute("history", tickets.historyFor(ticket));
        model.addAttribute("unreadCount", notifications.unreadCount(admin));
        return "admin/ticket-details";
    }

    @PostMapping("/tickets/{id}/accept")
    public String accept(@PathVariable UUID id, @RequestParam(required = false) String remarks,
                         Authentication authentication, RedirectAttributes redirectAttributes) {
        try {
            tickets.accept(id, remarks == null ? "" : remarks, authentication.getName());
            redirectAttributes.addFlashAttribute("success", "Ticket accepted.");
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/tickets/" + id;
    }

    @PostMapping("/tickets/{id}/reject")
    public String reject(@PathVariable UUID id, @RequestParam(required = false) String remarks,
                         Authentication authentication, RedirectAttributes redirectAttributes) {
        try {
            tickets.reject(id, remarks, authentication.getName());
            redirectAttributes.addFlashAttribute("success", "Ticket rejected.");
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/tickets/" + id;
    }

    @PostMapping("/tickets/{id}/assign")
    public String assign(@PathVariable UUID id, @RequestParam String managerName,
                         @RequestParam String managerContact, @RequestParam String team,
                         @RequestParam(required = false) LocalDateTime timeline,
                         Authentication authentication, RedirectAttributes redirectAttributes) {
        try {
            tickets.assign(id, managerName, managerContact, team, timeline, authentication.getName());
            redirectAttributes.addFlashAttribute("success", "Ticket assigned.");
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/tickets/" + id;
    }

    @PostMapping("/tickets/{id}/in-progress")
    public String inProgress(@PathVariable UUID id, Authentication authentication,
                             RedirectAttributes redirectAttributes) {
        try {
            tickets.updateStatus(id, TicketStatus.IN_PROGRESS, "Work started", authentication.getName());
            redirectAttributes.addFlashAttribute("success", "Ticket moved to in progress.");
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/tickets/" + id;
    }

    @PostMapping("/tickets/{id}/resolve")
    public String resolve(@PathVariable UUID id, @RequestParam String resolutionMessage,
                          Authentication authentication, RedirectAttributes redirectAttributes) {
        try {
            tickets.updateStatus(id, TicketStatus.RESOLVED, resolutionMessage, authentication.getName());
            redirectAttributes.addFlashAttribute("success", "Ticket resolved.");
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/tickets/" + id;
    }

    @PostMapping("/tickets/{id}/client-update")
    public String clientUpdate(@PathVariable UUID id, @RequestParam String message,
                               Authentication authentication, RedirectAttributes redirectAttributes) {
        try {
            tickets.updateClientVisibleMessage(id, message, authentication.getName());
            redirectAttributes.addFlashAttribute("success", "Client-visible update saved.");
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/tickets/" + id;
    }

    @PostMapping("/tickets/{id}/close")
    public String close(@PathVariable UUID id, Authentication authentication, RedirectAttributes redirectAttributes) {
        try {
            tickets.close(id, authentication.getName());
            redirectAttributes.addFlashAttribute("success", "Ticket closed.");
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/tickets/" + id;
    }

    @GetMapping("/clients")
    public String clients(Authentication authentication, Model model) {
        User admin = users.findByEmail(authentication.getName());
        model.addAttribute("user", admin);
        model.addAttribute("clients", users.clients());
        model.addAttribute("unreadCount", notifications.unreadCount(admin));
        return "admin/client-management";
    }

    @PostMapping("/clients/{id}/enabled")
    public String setEnabled(@PathVariable UUID id, @RequestParam boolean enabled) {
        users.setEnabled(id, enabled);
        return "redirect:/admin/clients";
    }

    @GetMapping("/reports")
    public String reports(Authentication authentication, Model model) {
        User admin = users.findByEmail(authentication.getName());
        model.addAttribute("user", admin);
        model.addAttribute("tickets", tickets.all());
        model.addAttribute("unreadCount", notifications.unreadCount(admin));
        return "admin/reports";
    }

    @GetMapping("/notifications")
    public String notifications(Authentication authentication, Model model) {
        User admin = users.findByEmail(authentication.getName());
        model.addAttribute("user", admin);
        model.addAttribute("notifications", notifications.forUser(admin));
        model.addAttribute("unreadCount", notifications.unreadCount(admin));
        return "admin/notifications";
    }

    @GetMapping("/profile")
    public String profile(Authentication authentication, Model model) {
        User admin = users.findByEmail(authentication.getName());
        model.addAttribute("user", admin);
        model.addAttribute("unreadCount", notifications.unreadCount(admin));
        return "admin/profile";
    }

    @GetMapping("/attachments/{attachmentId}")
    public ResponseEntity<Resource> download(@PathVariable UUID attachmentId) {
        TicketAttachment attachment = tickets.getAttachment(attachmentId);
        Resource resource = tickets.loadAttachment(attachment);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + attachment.getOriginalName() + "\"")
            .contentType(MediaType.parseMediaType(
                attachment.getContentType() == null ? "application/octet-stream" : attachment.getContentType()))
            .body(resource);
    }

    @PostMapping("/attachments/{attachmentId}/delete")
    public String deleteAttachment(@PathVariable UUID attachmentId, @RequestParam UUID ticketId,
                                   RedirectAttributes redirectAttributes) {
        try {
            tickets.deleteAttachment(attachmentId);
            redirectAttributes.addFlashAttribute("success", "Attachment deleted.");
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/tickets/" + ticketId;
    }
}
