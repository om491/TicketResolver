package com.Ticket.TicketResolver.repository;

import com.Ticket.TicketResolver.entity.User;
import com.Ticket.TicketResolver.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    long countByEmailIgnoreCase(String email);
    List<User> findByRoleOrderByFullNameAsc(Role role);
}
