package com.Ticket.TicketResolver.service;

import com.Ticket.TicketResolver.dto.TicketRequest;
import com.Ticket.TicketResolver.entity.*;
import com.Ticket.TicketResolver.enums.TicketStatus;
import com.Ticket.TicketResolver.enums.TicketType;
import com.Ticket.TicketResolver.exception.BadRequestException;
import com.Ticket.TicketResolver.exception.ResourceNotFoundException;
import com.Ticket.TicketResolver.repository.*;
import com.Ticket.TicketResolver.storage.FileStorageService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.TreeSet;
import java.util.UUID;

@Service
public class TicketService {
    private final TicketRepository tickets;
    private final TicketHistoryRepository histories;
    private final TicketAssignmentRepository assignments;
    private final TicketAttachmentRepository attachments;
    private final NotificationService notifications;
    private final FileStorageService storage;

    public TicketService(TicketRepository tickets, TicketHistoryRepository histories,
                         TicketAssignmentRepository assignments, TicketAttachmentRepository attachments,
                         NotificationService notifications, FileStorageService storage) {
        this.tickets = tickets;
        this.histories = histories;
        this.assignments = assignments;
        this.attachments = attachments;
        this.notifications = notifications;
        this.storage = storage;
    }

    @Transactional
    public Ticket create(TicketRequest request, MultipartFile attachment, User user) {
        if (request.getTicketType() == TicketType.SPECIFIC_TIMELINE) {
            if (request.getExpectedResolutionDate() == null)
                throw new BadRequestException("A preferred date and time is required for a specific timeline");
            if (!request.getExpectedResolutionDate().isAfter(LocalDateTime.now()))
                throw new BadRequestException("Choose a future date and time for the specific timeline");
        }
        Ticket ticket = new Ticket();
        ticket.setTicketNumber("TR-" + LocalDateTime.now().getYear() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        ticket.setSubject(request.getSubject().trim());
        ticket.setDescription(request.getDescription().trim());
        ticket.setSection(request.getSection().trim());
        ticket.setAffectedUser(request.getAffectedUser().trim());
        ticket.setReportingUser(user.getFullName());
        ticket.setContactDetail(request.getContactDetail().trim());
        ticket.setTicketType(request.getTicketType());
        ticket.setExpectedResolutionDate(request.getTicketType() == TicketType.SPECIFIC_TIMELINE
            ? request.getExpectedResolutionDate() : null);
        ticket.setPriority(request.getTicketType() == TicketType.IMMEDIATE ? "HIGH" : "NORMAL");
        ticket.setStatus(TicketStatus.PENDING);
        ticket.setCreatedBy(user);
        tickets.save(ticket);
        addHistory(ticket, TicketStatus.PENDING, "Ticket submitted", user.getEmail());

        if (attachment != null && !attachment.isEmpty()) {
            try {
                FileStorageService.StoredFile stored = storage.store(attachment);
                TicketAttachment entity = new TicketAttachment();
                entity.setTicket(ticket);
                entity.setOriginalName(stored.originalName());
                entity.setStoredName(stored.storedName());
                entity.setContentType(stored.contentType());
                entity.setSizeBytes(stored.size());
                entity.setStoragePath(stored.storagePath());
                attachments.save(entity);
            } catch (IOException ex) {
                throw new BadRequestException(ex.getMessage());
            }
        }
        notifications.notifyUser(user, "Your ticket " + ticket.getTicketNumber() + " was submitted.", ticket.getId());
        notifications.notifyAdmins("New ticket " + ticket.getTicketNumber() + " was submitted.", ticket.getId());
        return ticket;
    }

    public Ticket getOwnedTicket(UUID id, User user) {
        Ticket ticket = tickets.findWithOwnerById(id).orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
        if (!ticket.getCreatedBy().getId().equals(user.getId()))
            throw new ResourceNotFoundException("Ticket not found");
        return ticket;
    }

    public Ticket getById(UUID id) {
        return tickets.findWithOwnerById(id).orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
    }

    public List<Ticket> forClient(User user) { return tickets.findByCreatedByOrderByCreatedAtDesc(user); }
    public List<Ticket> all() { return tickets.findAllByOrderByCreatedAtDesc(); }
    public List<Ticket> byStatus(TicketStatus status) { return tickets.findByStatusOrderByCreatedAtDesc(status); }
    public List<Ticket> search(String query, TicketStatus status) { return tickets.search(query == null || query.isBlank() ? null : query.trim(), status); }

    public List<String> availableSections(User user) {
        TreeSet<String> sections = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        tickets.findDistinctSections().stream()
            .map(String::trim)
            .filter(section -> !section.isEmpty())
            .forEach(sections::add);
        if (user.getDepartment() != null && !user.getDepartment().isBlank())
            sections.add(user.getDepartment().trim());
        return List.copyOf(sections);
    }

    public Page<Ticket> forClientPage(User user, int page, int size, String sort, String direction) {
        return tickets.findByCreatedBy(user, pageable(page, size, sort, direction));
    }

    public Page<Ticket> searchClientPage(User user, String query, TicketStatus status,
                                         int page, int size, String sort, String direction) {
        return tickets.searchClientPage(user, blankToNull(query), status, pageable(page, size, sort, direction));
    }

    public List<Ticket> recent() { return tickets.findTop8ByOrderByCreatedAtDesc(); }
    public List<Ticket> recentForClient(User user) { return tickets.findTop8ByCreatedByOrderByCreatedAtDesc(user); }

    public Page<Ticket> searchPage(String query, TicketStatus status, String section, TicketType type,
                                   LocalDate from, LocalDate to, int page, int size, String sort, String direction) {
        if (from != null && to != null && from.isAfter(to))
            throw new BadRequestException("Start date must not be after end date");
        var start = from == null ? null : from.atStartOfDay().toInstant(ZoneOffset.UTC);
        var end = to == null ? null : to.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        return tickets.searchPage(blankToNull(query), status, blankToNull(section), type,
            start, end, pageable(page, size, sort, direction));
    }

    private Pageable pageable(int page, int size, String sort, String direction) {
        int safePage = Math.max(page, 0);
        int safeSize = size == 5 || size == 20 || size == 50 ? size : 10;
        String safeSort = List.of("createdAt", "subject", "status", "ticketNumber").contains(sort) ? sort : "createdAt";
        Sort.Direction safeDirection = "asc".equalsIgnoreCase(direction) ? Sort.Direction.ASC : Sort.Direction.DESC;
        return PageRequest.of(safePage, safeSize, Sort.by(safeDirection, safeSort));
    }

    private String blankToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }

    @Transactional
    public Ticket accept(UUID id, String remarks, String actorEmail) {
        Ticket ticket = getById(id);
        if (ticket.getStatus() != TicketStatus.PENDING)
            throw new BadRequestException("Only pending tickets can be accepted");
        ticket.setStatus(TicketStatus.ACCEPTED);
        ticket.setInternalRemarks(remarks);
        tickets.save(ticket);
        addHistory(ticket, TicketStatus.ACCEPTED, "Ticket accepted", actorEmail);
        notifications.notifyUser(ticket.getCreatedBy(), "Your ticket " + ticket.getTicketNumber() + " was accepted.", ticket.getId());
        return ticket;
    }

    @Transactional
    public Ticket reject(UUID id, String remarks, String actorEmail) {
        if (remarks == null || remarks.isBlank() || remarks.length() > 2000)
            throw new BadRequestException("A rejection reason is required and must be at most 2000 characters");
        Ticket ticket = getById(id);
        if (ticket.getStatus() != TicketStatus.PENDING)
            throw new BadRequestException("Only pending tickets can be rejected");
        ticket.setStatus(TicketStatus.REJECTED);
        ticket.setInternalRemarks(remarks.trim());
        tickets.save(ticket);
        addHistory(ticket, TicketStatus.REJECTED, "Ticket rejected: " + remarks.trim(), actorEmail);
        notifications.notifyUser(ticket.getCreatedBy(), "Your ticket " + ticket.getTicketNumber() + " was rejected.", ticket.getId());
        return ticket;
    }

    @Transactional
    public Ticket assign(UUID id, String managerName, String managerContact, String team,
                         LocalDateTime timeline, String actorEmail) {
        Ticket ticket = getById(id);
        if (ticket.getStatus() != TicketStatus.ACCEPTED)
            throw new BadRequestException("Ticket must be accepted before assignment");
        ticket.setAssignedManagerName(managerName);
        ticket.setAssignedManagerContact(managerContact);
        ticket.setAssignedTeam(team);
        if (timeline != null) ticket.setExpectedResolutionDate(timeline);
        ticket.setStatus(TicketStatus.ASSIGNED);
        tickets.save(ticket);
        TicketAssignment assignment = new TicketAssignment();
        assignment.setTicket(ticket);
        assignment.setManagerName(managerName);
        assignment.setManagerContact(managerContact);
        assignment.setTeamName(team);
        assignments.save(assignment);
        addHistory(ticket, TicketStatus.ASSIGNED, "Ticket assigned to " + team + " and manager " + managerName, actorEmail);
        notifications.notifyUser(ticket.getCreatedBy(), "Your ticket " + ticket.getTicketNumber() + " was assigned.", ticket.getId());
        return ticket;
    }

    @Transactional
    public Ticket updateStatus(UUID id, TicketStatus status, String message, String actorEmail) {
        Ticket ticket = getById(id);
        if (status != TicketStatus.IN_PROGRESS && status != TicketStatus.RESOLVED)
            throw new BadRequestException("Invalid status transition");
        if (status == TicketStatus.IN_PROGRESS && ticket.getStatus() != TicketStatus.ASSIGNED)
            throw new BadRequestException("Ticket must be assigned before work starts");
        if (status == TicketStatus.RESOLVED && ticket.getStatus() != TicketStatus.IN_PROGRESS)
            throw new BadRequestException("Ticket must be in progress before resolution");
        ticket.setStatus(status);
        if (status == TicketStatus.RESOLVED) ticket.setResolutionMessage(message);
        tickets.save(ticket);
        addHistory(ticket, status, message, actorEmail);
        notifications.notifyUser(ticket.getCreatedBy(),
            status == TicketStatus.RESOLVED
                ? "Your ticket " + ticket.getTicketNumber() + " was resolved."
                : "Your ticket " + ticket.getTicketNumber() + " is now in progress.", ticket.getId());
        return ticket;
    }

    @Transactional
    public Ticket updateClientVisibleMessage(UUID id, String message, String actorEmail) {
        if (message == null || message.isBlank() || message.length() > 2000)
            throw new BadRequestException("Client update must contain 1 to 2000 characters");
        Ticket ticket = getById(id);
        if (ticket.getStatus() == TicketStatus.REJECTED || ticket.getStatus() == TicketStatus.CLOSED)
            throw new BadRequestException("Client updates cannot be added to rejected or closed tickets");
        ticket.setClientUpdate(message.trim());
        tickets.save(ticket);
        addHistory(ticket, ticket.getStatus(), "Client update: " + message.trim(), actorEmail);
        notifications.notifyUser(ticket.getCreatedBy(),
            "There is an update on ticket " + ticket.getTicketNumber() + ".", ticket.getId());
        return ticket;
    }

    @Transactional
    public Ticket close(UUID id, String actorEmail) {
        Ticket ticket = getById(id);
        if (ticket.getStatus() != TicketStatus.RESOLVED)
            throw new BadRequestException("Only resolved tickets can be closed");
        ticket.setStatus(TicketStatus.CLOSED);
        tickets.save(ticket);
        addHistory(ticket, TicketStatus.CLOSED, "Ticket closed by administrator", actorEmail);
        notifications.notifyUser(ticket.getCreatedBy(),
            "Your ticket " + ticket.getTicketNumber() + " was closed.", ticket.getId());
        return ticket;
    }

    @Transactional
    public Ticket reopen(UUID id, User user) {
        Ticket ticket = getOwnedTicket(id, user);
        if (ticket.getStatus() != TicketStatus.RESOLVED)
            throw new BadRequestException("Only resolved tickets can be reopened");
        ticket.setStatus(TicketStatus.PENDING);
        ticket.setResolutionMessage(null);
        tickets.save(ticket);
        addHistory(ticket, TicketStatus.PENDING, "Ticket reopened by client", user.getEmail());
        notifications.notifyUser(user, "Your ticket " + ticket.getTicketNumber() + " was reopened.", ticket.getId());
        notifications.notifyAdmins("Client reopened ticket " + ticket.getTicketNumber() + ".", ticket.getId());
        return ticket;
    }

    private void addHistory(Ticket ticket, TicketStatus status, String message, String actorEmail) {
        TicketHistory history = new TicketHistory();
        history.setTicket(ticket);
        history.setStatus(status);
        history.setMessage(message);
        history.setActorEmail(actorEmail);
        histories.save(history);
        ticket.getHistories().add(0, history);
    }

    public TicketAttachment getAttachment(UUID id) {
        return attachments.findById(id).orElseThrow(() -> new ResourceNotFoundException("Attachment not found"));
    }

    public TicketAttachment getOwnedAttachment(UUID id, User owner) {
        TicketAttachment attachment = attachments.findWithTicketAndOwnerById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Attachment not found"));
        if (!attachment.getTicket().getCreatedBy().getId().equals(owner.getId()))
            throw new ResourceNotFoundException("Attachment not found");
        return attachment;
    }

    public List<TicketAttachment> attachmentsFor(Ticket ticket) {
        return attachments.findByTicket_IdOrderByCreatedAtAsc(ticket.getId());
    }

    public List<TicketHistory> historyFor(Ticket ticket) {
        return histories.findByTicket_IdOrderByChangedAtDesc(ticket.getId());
    }

    public List<TicketHistory> recentHistoryForClient(User user) {
        return histories.findTop8ByTicket_CreatedByOrderByChangedAtDesc(user);
    }

    public org.springframework.core.io.Resource loadAttachment(TicketAttachment attachment) {
        try {
            return storage.load(attachment.getStoragePath());
        } catch (IOException ex) {
            throw new BadRequestException("Attachment is unavailable");
        }
    }

    @Transactional
    public void deleteAttachment(UUID id) {
        TicketAttachment attachment = attachments.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Attachment not found"));
        try {
            storage.delete(attachment.getStoragePath());
        } catch (IOException ex) {
            throw new BadRequestException("Unable to delete attachment");
        }
        attachments.delete(attachment);
    }
}
