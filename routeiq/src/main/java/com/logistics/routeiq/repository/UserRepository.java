package com.logistics.routeiq.repository;

import com.logistics.routeiq.model.User;
import com.logistics.routeiq.model.UserRole;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {

	Optional<User> findByUsernameIgnoreCase(String username);

	Optional<User> findByEmailIgnoreCase(String email);

	Optional<User> findByOauthProviderAndOauthSubject(String oauthProvider, String oauthSubject);

	boolean existsByUsernameIgnoreCase(String username);

	boolean existsByEmailIgnoreCase(String email);

	long countByAccountStatus(String accountStatus);

	@Query("""
			SELECT DISTINCT u FROM User u
			LEFT JOIN u.roles r
			WHERE (:role IS NULL OR r.name = :role)
			  AND (:status = '' OR UPPER(u.accountStatus) = :status)
			  AND (:search = '' OR LOWER(u.username) LIKE :search
			       OR LOWER(u.email) LIKE :search
			       OR LOWER(COALESCE(u.displayName, '')) LIKE :search)
			""")
	Page<User> searchUsers(
			@Param("role") UserRole role,
			@Param("status") String status,
			@Param("search") String search,
			Pageable pageable);

	@Query("SELECT COUNT(DISTINCT u) FROM User u JOIN u.roles r WHERE r.name = :role")
	long countByRoleName(@Param("role") UserRole role);
}
