package com.Ticket.TicketResolver.entity;

import com.Ticket.TicketResolver.enums.TicketStatus;
import com.Ticket.TicketResolver.enums.TicketType;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "tickets", indexes = { @Index(name = "idx_ticket_number", columnList = "ticketNumber", unique = true),
		@Index(name = "idx_ticket_status", columnList = "status") })
public class Ticket {
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;
	@Column(nullable = false, unique = true)
	private String ticketNumber;
	@Column(nullable = false)
	private String subject;
	@Column(nullable = false, length = 4000)
	private String description;
	@Column(nullable = false)
	private String section;
	private String affectedUser;
	private String reportingUser;
	private String contactDetail;
	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private TicketType ticketType;
	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private TicketStatus status = TicketStatus.PENDING;
	private String priority = "NORMAL";
	private LocalDateTime expectedResolutionDate;
	private String assignedManagerName;
	private String assignedManagerContact;
	private String assignedTeam;
	@Column(length = 4000)
	private String internalRemarks;
	@Column(length = 4000)
	private String resolutionMessage;
	@Column(length = 2000)
	private String clientUpdate;
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private User createdBy;
	@OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, orphanRemoval = true)
	@org.hibernate.annotations.Fetch(org.hibernate.annotations.FetchMode.SUBSELECT)
	private List<TicketAttachment> attachments = new ArrayList<>();
	@OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, orphanRemoval = true)
	@org.hibernate.annotations.Fetch(org.hibernate.annotations.FetchMode.SUBSELECT)
	@OrderBy("changedAt DESC")
	private List<TicketHistory> histories = new ArrayList<>();
	@Column(nullable = false, updatable = false)
	private Instant createdAt = Instant.now();
	@Column(nullable = false)
	private Instant updatedAt = Instant.now();

	@PreUpdate
	void updateTimestamp() {
		updatedAt = Instant.now();
	}

	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public String getTicketNumber() {
		return ticketNumber;
	}

	public void setTicketNumber(String ticketNumber) {
		this.ticketNumber = ticketNumber;
	}

	public String getSubject() {
		return subject;
	}

	public void setSubject(String subject) {
		this.subject = subject;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public String getSection() {
		return section;
	}

	public void setSection(String section) {
		this.section = section;
	}

	public String getAffectedUser() {
		return affectedUser;
	}

	public void setAffectedUser(String affectedUser) {
		this.affectedUser = affectedUser;
	}

	public String getReportingUser() {
		return reportingUser;
	}

	public void setReportingUser(String reportingUser) {
		this.reportingUser = reportingUser;
	}

	public String getContactDetail() {
		return contactDetail;
	}

	public void setContactDetail(String contactDetail) {
		this.contactDetail = contactDetail;
	}

	public TicketType getTicketType() {
		return ticketType;
	}

	public void setTicketType(TicketType ticketType) {
		this.ticketType = ticketType;
	}

	public TicketStatus getStatus() {
		return status;
	}

	public void setStatus(TicketStatus status) {
		this.status = status;
	}

	public String getPriority() {
		return priority;
	}

	public void setPriority(String priority) {
		this.priority = priority;
	}

	public LocalDateTime getExpectedResolutionDate() {
		return expectedResolutionDate;
	}

	public void setExpectedResolutionDate(LocalDateTime expectedResolutionDate) {
		this.expectedResolutionDate = expectedResolutionDate;
	}

	public String getAssignedManagerName() {
		return assignedManagerName;
	}

	public void setAssignedManagerName(String assignedManagerName) {
		this.assignedManagerName = assignedManagerName;
	}

	public String getAssignedManagerContact() {
		return assignedManagerContact;
	}

	public void setAssignedManagerContact(String assignedManagerContact) {
		this.assignedManagerContact = assignedManagerContact;
	}

	public String getAssignedTeam() {
		return assignedTeam;
	}

	public void setAssignedTeam(String assignedTeam) {
		this.assignedTeam = assignedTeam;
	}

	public String getInternalRemarks() {
		return internalRemarks;
	}

	public void setInternalRemarks(String internalRemarks) {
		this.internalRemarks = internalRemarks;
	}

	public String getResolutionMessage() {
		return resolutionMessage;
	}

	public void setResolutionMessage(String resolutionMessage) {
		this.resolutionMessage = resolutionMessage;
	}

	public String getClientUpdate() {
		return clientUpdate;
	}

	public void setClientUpdate(String clientUpdate) {
		this.clientUpdate = clientUpdate;
	}

	public User getCreatedBy() {
		return createdBy;
	}

	public void setCreatedBy(User createdBy) {
		this.createdBy = createdBy;
	}

	public List<TicketAttachment> getAttachments() {
		return attachments;
	}

	public List<TicketHistory> getHistories() {
		return histories;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
