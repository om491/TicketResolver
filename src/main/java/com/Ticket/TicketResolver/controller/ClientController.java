package com.Ticket.TicketResolver.controller;

import com.Ticket.TicketResolver.dto.TicketRequest;
import com.Ticket.TicketResolver.entity.Ticket;
import com.Ticket.TicketResolver.entity.TicketAttachment;
import com.Ticket.TicketResolver.entity.User;
import com.Ticket.TicketResolver.enums.TicketStatus;
import com.Ticket.TicketResolver.enums.TicketType;
import com.Ticket.TicketResolver.exception.BadRequestException;
import com.Ticket.TicketResolver.service.NotificationService;
import com.Ticket.TicketResolver.service.TicketService;
import com.Ticket.TicketResolver.service.UserService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.LocalDateTime;
import java.util.UUID;

@Controller
@RequestMapping("/client")
public class ClientController {
    private final TicketService tickets;
    private final UserService users;
    private final NotificationService notifications;

    public ClientController(TicketService tickets, UserService users, NotificationService notifications) {
        this.tickets = tickets;
        this.users = users;
        this.notifications = notifications;
    }

    @GetMapping("/tickets")
    public String tickets(Authentication authentication, Model model,
                          @RequestParam(defaultValue = "0") int page,
                          @RequestParam(defaultValue = "10") int size,
                          @RequestParam(defaultValue = "createdAt") String sort,
                          @RequestParam(defaultValue = "desc") String direction,
                          @RequestParam(required = false) String query,
                          @RequestParam(required = false) TicketStatus status) {
        User user = users.findByEmail(authentication.getName());
        var ticketPage = tickets.searchClientPage(user, query, status, page, size, sort, direction);
        model.addAttribute("user", user);
        model.addAttribute("ticketPage", ticketPage);
        model.addAttribute("tickets", ticketPage.getContent());
        model.addAttribute("query", query);
        model.addAttribute("status", status);
        model.addAttribute("statuses", TicketStatus.values());
        model.addAttribute("pageSize", size == 5 || size == 20 || size == 50 ? size : 10);
        model.addAttribute("sort", sort);
        model.addAttribute("direction", direction);
        model.addAttribute("unreadCount", notifications.unreadCount(user));
        return "client/my-tickets";
    }

    @GetMapping("/raise-ticket")
    public String raiseTicket(Authentication authentication, Model model) {
        User user = users.findByEmail(authentication.getName());
        TicketRequest request = new TicketRequest();
        request.setReportingUser(user.getFullName());
        request.setContactDetail(user.getMobileNumber());
        model.addAttribute("ticket", request);
        addTicketFormModel(model, user);
        return "client/raise-ticket";
    }

    @PostMapping("/tickets")
    public String createTicket(@Valid @ModelAttribute("ticket") TicketRequest request,
                               BindingResult bindingResult,
                               @RequestParam(value = "attachment", required = false) MultipartFile attachment,
                               Authentication authentication, Model model,
                               RedirectAttributes redirectAttributes) {
        User user = users.findByEmail(authentication.getName());
        var availableSections = tickets.availableSections(user);
        if (request.getSection() != null && !availableSections.stream()
            .anyMatch(section -> section.equalsIgnoreCase(request.getSection().trim()))) {
            bindingResult.rejectValue("section", "ticket.section.unavailable",
                "Choose one of the available sections.");
        }
        if (request.getTicketType() == TicketType.SPECIFIC_TIMELINE &&
            (request.getExpectedResolutionDate() == null ||
                !request.getExpectedResolutionDate().isAfter(LocalDateTime.now()))) {
            bindingResult.rejectValue("expectedResolutionDate", "ticket.timeline.invalid",
                "Choose a future date and time.");
        }
        if (bindingResult.hasErrors()) {
            addTicketFormModel(model, user);
            return "client/raise-ticket";
        }
        try {
            Ticket ticket = tickets.create(request, attachment, user);
            redirectAttributes.addFlashAttribute("success", "Ticket " + ticket.getTicketNumber() + " was submitted.");
            return "redirect:/client/tickets/" + ticket.getId();
        } catch (BadRequestException ex) {
            model.addAttribute("error", ex.getMessage());
            addTicketFormModel(model, user);
            return "client/raise-ticket";
        }
    }

    private void addTicketFormModel(Model model, User user) {
        model.addAttribute("user", user);
        model.addAttribute("availableSections", tickets.availableSections(user));
        model.addAttribute("ticketTypes", TicketType.values());
        model.addAttribute("notifications", notifications.forUser(user));
        model.addAttribute("unreadCount", notifications.unreadCount(user));
    }

    @GetMapping("/tickets/{id}")
    public String ticketDetails(@PathVariable UUID id, Authentication authentication, Model model) {
        User user = users.findByEmail(authentication.getName());
        Ticket ticket = tickets.getOwnedTicket(id, user);
        model.addAttribute("user", user);
        model.addAttribute("ticket", ticket);
        model.addAttribute("attachments", tickets.attachmentsFor(ticket));
        model.addAttribute("history", tickets.historyFor(ticket));
        model.addAttribute("unreadCount", notifications.unreadCount(user));
        return "client/ticket-details";
    }

    @PostMapping("/tickets/{id}/reopen")
    public String reopen(@PathVariable UUID id, Authentication authentication, RedirectAttributes redirectAttributes) {
        User user = users.findByEmail(authentication.getName());
        try {
            Ticket ticket = tickets.reopen(id, user);
            redirectAttributes.addFlashAttribute("success", "Ticket " + ticket.getTicketNumber() + " was reopened.");
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/client/tickets/" + id;
    }

    @GetMapping("/notifications")
    public String notifications(Authentication authentication, Model model) {
        User user = users.findByEmail(authentication.getName());
        model.addAttribute("user", user);
        model.addAttribute("notifications", notifications.forUser(user));
        model.addAttribute("unreadCount", notifications.unreadCount(user));
        return "client/notifications";
    }

    @PostMapping("/notifications/read")
    public String markRead(Authentication authentication) {
        notifications.markAllRead(users.findByEmail(authentication.getName()));
        return "redirect:/client/notifications";
    }

    @GetMapping("/profile")
    public String profile(Authentication authentication, Model model) {
        User user = users.findByEmail(authentication.getName());
        model.addAttribute("user", user);
        model.addAttribute("unreadCount", notifications.unreadCount(user));
        return "client/profile";
    }

    @PostMapping("/password")
    public String changePassword(@RequestParam String currentPassword, @RequestParam String newPassword,
                                 Authentication authentication, RedirectAttributes redirectAttributes) {
        User user = users.findByEmail(authentication.getName());
        try {
            users.changePassword(user, currentPassword, newPassword);
            redirectAttributes.addFlashAttribute("success", "Password changed.");
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/client/profile";
    }

    @GetMapping("/attachments/{attachmentId}")
    public ResponseEntity<Resource> download(@PathVariable UUID attachmentId,
                                             Authentication authentication) {
        User user = users.findByEmail(authentication.getName());
        TicketAttachment attachment = tickets.getOwnedAttachment(attachmentId, user);
        Resource resource = tickets.loadAttachment(attachment);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + attachment.getOriginalName() + "\"")
            .contentType(MediaType.parseMediaType(
                attachment.getContentType() == null ? "application/octet-stream" : attachment.getContentType()))
            .body(resource);
    }
}
