package com.logistics.routeiq.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "users")
public class User {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 50)
	private String username;

	@Column(nullable = false, unique = true, length = 254)
	private String email;

	@Column(nullable = false)
	private String passwordHash;

	@Column(length = 100)
	private String displayName;

	@Column(length = 30)
	private String phoneNumber;

	@Column(length = 255)
	private String address;

	@ManyToMany(fetch = FetchType.EAGER)
	@JoinTable(
			name = "user_roles",
			joinColumns = @JoinColumn(name = "user_id"),
			inverseJoinColumns = @JoinColumn(name = "role_id"))
	private Set<Role> roles = new HashSet<>();

	@Column(nullable = false)
	private boolean enabled = true;

	/**
	 * Account status for suspension/activation.
	 * Values: ACTIVE, PENDING_APPROVAL, REJECTED, SUSPENDED
	 */
	@Column(nullable = false, length = 30)
	private String accountStatus = "ACTIVE";

	@Column(length = 30)
	private String oauthProvider;

	@Column(length = 255)
	private String oauthSubject;

	@Column(nullable = false)
	private boolean emailVerified = false;

	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt = LocalDateTime.now();

	@Column
	private LocalDateTime updatedAt = LocalDateTime.now();

	protected User() {
	}

	public User(String username, String email, String passwordHash, String displayName) {
		this.username = username;
		this.email = email;
		this.passwordHash = passwordHash;
		this.displayName = displayName;
	}

	@PreUpdate
	public void preUpdate() {
		this.updatedAt = LocalDateTime.now();
	}

	public Long getId() { return id; }

	public String getUsername() { return username; }
	public void setUsername(String username) { this.username = username; }

	public String getEmail() { return email; }
	public void setEmail(String email) { this.email = email; }

	public String getPasswordHash() { return passwordHash; }
	public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

	public String getDisplayName() { return displayName; }
	public void setDisplayName(String displayName) { this.displayName = displayName; }

	public String getPhoneNumber() { return phoneNumber; }
	public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }

	public String getAddress() { return address; }
	public void setAddress(String address) { this.address = address; }

	public UserRole getRole() {
		return roles.stream()
				.map(Role::getName)
				.findFirst()
				.orElse(UserRole.USER);
	}

	public boolean isEnabled() { return enabled; }
	public void setEnabled(boolean enabled) { this.enabled = enabled; }

	public String getAccountStatus() { return accountStatus; }
	public void setAccountStatus(String accountStatus) { this.accountStatus = accountStatus; }

	public String getOauthProvider() { return oauthProvider; }
	public void setOauthProvider(String oauthProvider) { this.oauthProvider = oauthProvider; }

	public String getOauthSubject() { return oauthSubject; }
	public void setOauthSubject(String oauthSubject) { this.oauthSubject = oauthSubject; }

	public boolean isEmailVerified() { return emailVerified; }
	public void setEmailVerified(boolean emailVerified) { this.emailVerified = emailVerified; }

	public LocalDateTime getCreatedAt() { return createdAt; }
	public LocalDateTime getUpdatedAt() { return updatedAt; }

	public void setRole(Role role) {
		this.roles.clear();
		this.roles.add(role);
	}

	public Set<Role> getRoles() { return roles; }
}
