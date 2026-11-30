package com.logistics.routeiq.repository;

import com.logistics.routeiq.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * User repository – shared with Member 1 (Nitheesh).
 * Nitheesh's auth module will use the same repository; keep method
 * signatures compatible.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
}
