package com.Ticket.TicketResolver.repository;

import com.Ticket.TicketResolver.entity.Ticket;
import com.Ticket.TicketResolver.entity.User;
import com.Ticket.TicketResolver.enums.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.Collection;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TicketRepository extends JpaRepository<Ticket, UUID> {
    List<Ticket> findByCreatedByOrderByCreatedAtDesc(User user);
    List<Ticket> findAllByOrderByCreatedAtDesc();
    List<Ticket> findByStatusOrderByCreatedAtDesc(TicketStatus status);
    Optional<Ticket> findByTicketNumber(String ticketNumber);
    long countByCreatedBy(User user);
    long countByCreatedByAndStatus(User user, TicketStatus status);
    long countByCreatedByAndStatusIn(User user, Collection<TicketStatus> statuses);
    long countByStatus(TicketStatus status);

    @Query("select distinct t.section from Ticket t where t.section is not null and t.section <> '' order by t.section")
    List<String> findDistinctSections();

    @EntityGraph(attributePaths = "createdBy")
    Page<Ticket> findByCreatedBy(User user, Pageable pageable);

    @EntityGraph(attributePaths = "createdBy")
    @Query(value = """
        select t from Ticket t
        where t.createdBy = :owner
          and (:status is null or t.status = :status)
          and (:query is null or lower(t.ticketNumber) like lower(concat('%', :query, '%'))
            or lower(t.subject) like lower(concat('%', :query, '%')))
        """,
        countQuery = """
        select count(t) from Ticket t
        where t.createdBy = :owner
          and (:status is null or t.status = :status)
          and (:query is null or lower(t.ticketNumber) like lower(concat('%', :query, '%'))
            or lower(t.subject) like lower(concat('%', :query, '%')))
        """)
    Page<Ticket> searchClientPage(@Param("owner") User owner, @Param("query") String query,
                                  @Param("status") TicketStatus status, Pageable pageable);

    @EntityGraph(attributePaths = "createdBy")
    List<Ticket> findTop8ByCreatedByOrderByCreatedAtDesc(User user);

    @EntityGraph(attributePaths = "createdBy")
    Optional<Ticket> findWithOwnerById(UUID id);

    @EntityGraph(attributePaths = "createdBy")
    List<Ticket> findTop8ByOrderByCreatedAtDesc();

    @Query("""
        select t from Ticket t
        where (:status is null or t.status = :status)
          and (:query is null or lower(t.ticketNumber) like lower(concat('%', :query, '%'))
            or lower(t.subject) like lower(concat('%', :query, '%'))
            or lower(t.createdBy.fullName) like lower(concat('%', :query, '%'))
            or lower(t.section) like lower(concat('%', :query, '%')))
        order by t.createdAt desc
    """)
    List<Ticket> search(@Param("query") String query, @Param("status") TicketStatus status);

    @EntityGraph(attributePaths = "createdBy")
    @Query(value = """
        select t from Ticket t
        where (:status is null or t.status = :status)
          and (:query is null or lower(t.ticketNumber) like lower(concat('%', :query, '%'))
            or lower(t.subject) like lower(concat('%', :query, '%'))
            or lower(t.createdBy.fullName) like lower(concat('%', :query, '%')))
          and (:section is null or lower(t.section) = lower(:section))
          and (:type is null or t.ticketType = :type)
          and (:fromDate is null or t.createdAt >= :fromDate)
          and (:toDate is null or t.createdAt < :toDate)
        """,
        countQuery = """
        select count(t) from Ticket t
        where (:status is null or t.status = :status)
          and (:query is null or lower(t.ticketNumber) like lower(concat('%', :query, '%'))
            or lower(t.subject) like lower(concat('%', :query, '%'))
            or lower(t.createdBy.fullName) like lower(concat('%', :query, '%')))
          and (:section is null or lower(t.section) = lower(:section))
          and (:type is null or t.ticketType = :type)
          and (:fromDate is null or t.createdAt >= :fromDate)
          and (:toDate is null or t.createdAt < :toDate)
        """)
    Page<Ticket> searchPage(@Param("query") String query, @Param("status") TicketStatus status,
                            @Param("section") String section, @Param("type") com.Ticket.TicketResolver.enums.TicketType type,
                            @Param("fromDate") Instant fromDate, @Param("toDate") Instant toDate,
                            Pageable pageable);
}
