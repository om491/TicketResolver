package com.Ticket.TicketResolver;

import com.Ticket.TicketResolver.entity.*;
import com.Ticket.TicketResolver.enums.*;
import com.Ticket.TicketResolver.repository.*;
import com.Ticket.TicketResolver.storage.FileStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MvcWorkflowIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private TicketRepository tickets;
    @Autowired private TicketAttachmentRepository attachments;
    @Autowired private TicketHistoryRepository histories;
    @Autowired private AnnouncementRepository announcements;
    @MockitoBean private FileStorageService storage;

    private User client;
    private User admin;

    @BeforeEach
    void setUp() {
        client = saveUser("mvc-client@example.com", Role.CLIENT);
        admin = saveUser("mvc-admin@example.com", Role.ADMIN);
    }

    @Test
    void clientTicketDetailLoadsAttachmentsAndHistoryWithoutLeakingInternalRemarks() throws Exception {
        Ticket ticket = saveTicket(client, "Lazy loading integration check", TicketStatus.PENDING);
        ticket.setInternalRemarks("ADMIN_ONLY_PRIVATE_NOTE");
        TicketAttachment attachment = new TicketAttachment();
        attachment.setTicket(ticket);
        attachment.setOriginalName("report.pdf");
        attachment.setStoredName(UUID.randomUUID() + ".pdf");
        attachment.setContentType("application/pdf");
        attachment.setSizeBytes(20);
        attachment.setStoragePath("opaque-key.pdf");
        attachments.saveAndFlush(attachment);
        TicketHistory history = new TicketHistory();
        history.setTicket(ticket);
        history.setStatus(TicketStatus.PENDING);
        history.setMessage("Ticket submitted");
        history.setActorEmail(client.getEmail());
        histories.saveAndFlush(history);

        mvc.perform(get("/client/tickets/{id}", ticket.getId())
                .with(user(client.getEmail()).roles("CLIENT")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("report.pdf")))
            .andExpect(content().string(containsString("Ticket submitted")))
            .andExpect(content().string(org.hamcrest.Matchers.not(containsString("ADMIN_ONLY_PRIVATE_NOTE"))));
    }

    @Test
    void clientCannotReadAnotherClientsTicketOrAttachment() throws Exception {
        Ticket ticket = saveTicket(client, "Private ticket", TicketStatus.PENDING);
        TicketAttachment attachment = new TicketAttachment();
        attachment.setTicket(ticket);
        attachment.setOriginalName("report.pdf");
        attachment.setStoredName(UUID.randomUUID() + ".pdf");
        attachment.setContentType("application/pdf");
        attachment.setSizeBytes(20);
        attachment.setStoragePath("private-key.pdf");
        attachments.saveAndFlush(attachment);
        User other = saveUser("mvc-other@example.com", Role.CLIENT);

        mvc.perform(get("/client/tickets/{id}", ticket.getId()).with(user(other.getEmail()).roles("CLIENT")))
            .andExpect(status().isNotFound());
        mvc.perform(get("/client/attachments/{id}", attachment.getId()).with(user(other.getEmail()).roles("CLIENT")))
            .andExpect(status().isNotFound());
    }

    @Test
    void clientTicketListAppliesPageAndSearchQuery() throws Exception {
        saveTicket(client, "Quarterly access", TicketStatus.PENDING);
        saveTicket(client, "Hardware request", TicketStatus.RESOLVED);

        mvc.perform(get("/client/tickets")
                .param("page", "0").param("size", "5").param("query", "Quarterly")
                .with(user(client.getEmail()).roles("CLIENT")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Quarterly access")))
            .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Hardware request"))));
    }

    @Test
    void clientTicketFormUsesProfileDetailsAndAvailableSections() throws Exception {
        mvc.perform(get("/client/raise-ticket").with(user(client.getEmail()).roles("CLIENT")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Tell us what you need")))
            .andExpect(content().string(containsString("value=\"IT\"")))
            .andExpect(content().string(containsString("value=\"MVC Tester\"")))
            .andExpect(content().string(containsString("value=\"1234567890\"")))
            .andExpect(content().string(containsString("Immediate")))
            .andExpect(content().string(containsString("Specific Timeline")))
            .andExpect(content().string(containsString("Timeline Decided by Our Team")));
    }

    @Test
    void invalidRequiredFieldsAndPastSpecificTimelineDoNotCreateTicket() throws Exception {
        String pastDate = LocalDateTime.now().minusDays(1)
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"));

        mvc.perform(post("/client/tickets")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("subject", "Invalid request")
                .param("description", "A request with an invalid date")
                .param("section", "IT")
                .param("contactDetail", "1234567890")
                .param("ticketType", "SPECIFIC_TIMELINE")
                .param("expectedResolutionDate", pastDate)
                .with(user(client.getEmail()).roles("CLIENT"))
                .with(csrf()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Choose a future date and time.")))
            .andExpect(content().string(containsString("must not be blank")));

        org.junit.jupiter.api.Assertions.assertEquals(0, tickets.countByCreatedBy(client));
    }

    @Test
    void adminCanCreatePublishedAnnouncementAndItIsPersisted() throws Exception {
        mvc.perform(post("/admin/announcements").with(user(admin.getEmail()).roles("ADMIN")).with(csrf())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("title", "Service maintenance")
                .param("content", "Service will be unavailable briefly.")
                .param("published", "true"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/admin/announcements"));

        var published = announcements.findByPublishedTrueOrderByUpdatedAtDesc();
        org.junit.jupiter.api.Assertions.assertTrue(
            published.stream().anyMatch(item -> item.getTitle().equals("Service maintenance")));
    }

    @Test
    void dashboardsRenderDatabaseAnnouncementsAndRealCounts() throws Exception {
        saveTicket(client, "Dashboard ticket", TicketStatus.PENDING);
        Announcement announcement = new Announcement();
        announcement.setTitle("Planned maintenance");
        announcement.setContent("Maintenance notice for the week.");
        announcement.setPublished(true);
        announcement.setCreatedBy(admin);
        announcements.saveAndFlush(announcement);

        mvc.perform(get("/client/dashboard").with(user(client.getEmail()).roles("CLIENT")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Tell us what you need")))
            .andExpect(content().string(containsString("Planned maintenance")))
            .andExpect(content().string(containsString("Dashboard ticket")));
        mvc.perform(get("/admin/dashboard").with(user(admin.getEmail()).roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Planned maintenance")))
            .andExpect(content().string(containsString("Dashboard ticket")));
    }

    @Test
    void authorizedClientCanDownloadOwnedAttachment() throws Exception {
        Ticket ticket = saveTicket(client, "Download authorization", TicketStatus.PENDING);
        TicketAttachment attachment = new TicketAttachment();
        attachment.setTicket(ticket);
        attachment.setOriginalName("report.pdf");
        attachment.setStoredName(UUID.randomUUID() + ".pdf");
        attachment.setContentType("application/pdf");
        attachment.setSizeBytes(20);
        attachment.setStoragePath("opaque-download.pdf");
        attachments.saveAndFlush(attachment);
        when(storage.load("opaque-download.pdf")).thenReturn(new ByteArrayResource("%PDF-1.7".getBytes()));

        mvc.perform(get("/client/attachments/{id}", attachment.getId())
                .with(user(client.getEmail()).roles("CLIENT")))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Disposition", containsString("report.pdf")));
    }

    @Test
    void clientTicketFormStoresTicketAndAttachmentThroughBackend() throws Exception {
        when(storage.store(any())).thenReturn(new FileStorageService.StoredFile(
            "evidence.pdf", UUID.randomUUID() + ".pdf", "application/pdf", 8, "stored-evidence.pdf"));
        MockMultipartFile file = new MockMultipartFile(
            "attachment", "evidence.pdf", "application/pdf", "%PDF-1.7".getBytes());

        mvc.perform(multipart("/client/tickets").file(file)
                .param("subject", "Upload through MVC")
                .param("description", "Validate the upload flow")
                .param("section", "IT")
                .param("affectedUser", "Requester")
                .param("reportingUser", "Reporter")
                .param("contactDetail", "1234567890")
                .param("ticketType", "TEAM_DECIDED_TIMELINE")
                .with(user(client.getEmail()).roles("CLIENT"))
                .with(csrf()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrlPattern("/client/tickets/*"));

        Ticket saved = tickets.findByCreatedByOrderByCreatedAtDesc(client).stream()
            .filter(item -> item.getSubject().equals("Upload through MVC"))
            .findFirst().orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals(TicketStatus.PENDING, saved.getStatus());
        org.junit.jupiter.api.Assertions.assertEquals(client.getId(), saved.getCreatedBy().getId());
        org.junit.jupiter.api.Assertions.assertEquals("MVC Tester", saved.getReportingUser());
        org.junit.jupiter.api.Assertions.assertEquals("1234567890", saved.getContactDetail());
        org.junit.jupiter.api.Assertions.assertTrue(saved.getTicketNumber().startsWith("TR-"));
        org.junit.jupiter.api.Assertions.assertEquals(1, attachments.findByTicket_IdOrderByCreatedAtAsc(saved.getId()).size());
        mvc.perform(get("/client/tickets").with(user(client.getEmail()).roles("CLIENT")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString(saved.getTicketNumber())));
    }

    private User saveUser(String email, Role role) {
        User user = new User();
        user.setFullName("MVC Tester");
        user.setEmail(email);
        user.setMobileNumber("1234567890");
        user.setDepartment("IT");
        user.setPassword("hashed");
        user.setRole(role);
        return users.saveAndFlush(user);
    }

    private Ticket saveTicket(User owner, String subject, TicketStatus status) {
        Ticket ticket = new Ticket();
        ticket.setTicketNumber("MVC-" + UUID.randomUUID());
        ticket.setSubject(subject);
        ticket.setDescription("Integration test ticket");
        ticket.setSection("IT");
        ticket.setTicketType(TicketType.TEAM_DECIDED_TIMELINE);
        ticket.setStatus(status);
        ticket.setCreatedBy(owner);
        return tickets.saveAndFlush(ticket);
    }
}
