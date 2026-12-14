package com.Ticket.TicketResolver.dto;

import com.Ticket.TicketResolver.enums.TicketType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDateTime;

public class TicketRequest {
    @NotBlank @Size(max = 200)
    private String subject;
    @NotBlank @Size(max = 4000)
    private String description;
    @NotBlank @Size(max = 120)
    private String section;
    @NotBlank @Size(max = 120)
    private String affectedUser;
    private String reportingUser;
    @NotBlank @Pattern(regexp = "[+0-9 ()\\-]{7,20}")
    private String contactDetail;
    @NotNull
    private TicketType ticketType = TicketType.TEAM_DECIDED_TIMELINE;
    private LocalDateTime expectedResolutionDate;

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getSection() { return section; }
    public void setSection(String section) { this.section = section; }
    public String getAffectedUser() { return affectedUser; }
    public void setAffectedUser(String affectedUser) { this.affectedUser = affectedUser; }
    public String getReportingUser() { return reportingUser; }
    public void setReportingUser(String reportingUser) { this.reportingUser = reportingUser; }
    public String getContactDetail() { return contactDetail; }
    public void setContactDetail(String contactDetail) { this.contactDetail = contactDetail; }
    public TicketType getTicketType() { return ticketType; }
    public void setTicketType(TicketType ticketType) { this.ticketType = ticketType; }
    public LocalDateTime getExpectedResolutionDate() { return expectedResolutionDate; }
    public void setExpectedResolutionDate(LocalDateTime expectedResolutionDate) { this.expectedResolutionDate = expectedResolutionDate; }
}
