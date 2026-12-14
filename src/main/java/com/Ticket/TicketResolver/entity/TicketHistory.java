package com.Ticket.TicketResolver.entity;

import com.Ticket.TicketResolver.enums.TicketStatus;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ticket_history")
public class TicketHistory {
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private Ticket ticket;
	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private TicketStatus status;
	@Column(nullable = false, length = 2000)
	private String message;
	private String actorEmail;
	@Column(nullable = false)
	private Instant changedAt = Instant.now();

	public UUID getId() {
		return id;
	}

	public Ticket getTicket() {
		return ticket;
	}

	public void setTicket(Ticket ticket) {
		this.ticket = ticket;
	}

	public TicketStatus getStatus() {
		return status;
	}

	public void setStatus(TicketStatus status) {
		this.status = status;
	}

	public String getMessage() {
		return message;
	}

	public void setMessage(String message) {
		this.message = message;
	}

	public String getActorEmail() {
		return actorEmail;
	}

	public void setActorEmail(String actorEmail) {
		this.actorEmail = actorEmail;
	}

	public Instant getChangedAt() {
		return changedAt;
	}
}
