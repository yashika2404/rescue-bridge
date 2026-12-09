package com.lifesync.user;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    List<User> findByRoleAndAccountStatus(Role role, AccountStatus status);
    Page<User> findByRole(Role role, Pageable pageable);
    long countByRole(Role role);
    long countByRoleAndAccountStatus(Role role, AccountStatus status);
}
