package com.Ticket.TicketResolver.controller;

import com.Ticket.TicketResolver.dto.AnnouncementRequest;
import com.Ticket.TicketResolver.entity.User;
import com.Ticket.TicketResolver.service.AnnouncementService;
import com.Ticket.TicketResolver.service.NotificationService;
import com.Ticket.TicketResolver.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.UUID;

@Controller
@RequestMapping("/admin/announcements")
public class AnnouncementController {
    private final AnnouncementService announcements;
    private final UserService users;
    private final NotificationService notifications;

    public AnnouncementController(AnnouncementService announcements, UserService users, NotificationService notifications) {
        this.announcements = announcements;
        this.users = users;
        this.notifications = notifications;
    }

    @GetMapping
    public String list(@RequestParam(required = false) UUID edit, Authentication authentication, Model model) {
        User admin = users.findByEmail(authentication.getName());
        model.addAttribute("user", admin);
        model.addAttribute("unreadCount", notifications.unreadCount(admin));
        model.addAttribute("announcements", announcements.all());
        AnnouncementRequest request = new AnnouncementRequest();
        if (edit != null) {
            var existing = announcements.get(edit);
            request.setTitle(existing.getTitle());
            request.setContent(existing.getContent());
            request.setPublished(existing.isPublished());
        }
        model.addAttribute("announcement", request);
        model.addAttribute("editingId", edit);
        return "admin/announcements";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("announcement") AnnouncementRequest request,
                         BindingResult result, Authentication authentication, Model model,
                         RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) return invalidForm(authentication, model);
        announcements.create(request, users.findByEmail(authentication.getName()));
        redirectAttributes.addFlashAttribute("success", "Announcement created.");
        return "redirect:/admin/announcements";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable UUID id, @Valid @ModelAttribute("announcement") AnnouncementRequest request,
                         BindingResult result, Authentication authentication, Model model,
                         RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("editingId", id);
            return invalidForm(authentication, model);
        }
        announcements.update(id, request);
        redirectAttributes.addFlashAttribute("success", "Announcement updated.");
        return "redirect:/admin/announcements";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable UUID id, RedirectAttributes redirectAttributes) {
        announcements.delete(id);
        redirectAttributes.addFlashAttribute("success", "Announcement deleted.");
        return "redirect:/admin/announcements";
    }

    private String invalidForm(Authentication authentication, Model model) {
        User admin = users.findByEmail(authentication.getName());
        model.addAttribute("user", admin);
        model.addAttribute("unreadCount", notifications.unreadCount(admin));
        model.addAttribute("announcements", announcements.all());
        if (!model.containsAttribute("editingId")) model.addAttribute("editingId", null);
        return "admin/announcements";
    }
}
