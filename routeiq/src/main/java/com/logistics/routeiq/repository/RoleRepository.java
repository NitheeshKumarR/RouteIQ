package com.logistics.routeiq.repository;

import com.logistics.routeiq.model.Role;
import com.logistics.routeiq.model.UserRole;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, Long> {
	Optional<Role> findByName(UserRole name);
}
