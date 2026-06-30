package com.example.concurrent_order_processing.user.repository;

import com.example.concurrent_order_processing.user.entity.User;
import com.example.concurrent_order_processing.user.enums.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByRole(UserRole role);

    List<User> findByRole(UserRole role);
}
