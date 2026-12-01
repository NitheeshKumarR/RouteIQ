package com.logistics.routeiq.service;

import com.logistics.routeiq.config.AdminAccount;
import com.logistics.routeiq.config.JwtTokenProvider;
import com.logistics.routeiq.dto.UserResponse;
import com.logistics.routeiq.model.Driver;
import com.logistics.routeiq.model.Role;
import com.logistics.routeiq.model.User;
import com.logistics.routeiq.model.UserRole;
import com.logistics.routeiq.repository.DriverRepository;
import com.logistics.routeiq.repository.RoleRepository;
import com.logistics.routeiq.repository.UserRepository;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

/**
 * Handles Google OAuth 2.0 authentication and safe verified-email account linking.
 * Requires GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET environment variables for live verification.
 */
@Service
public class GoogleOAuthService {

	public record GoogleProfile(String subject, String email, boolean emailVerified, String name) {}

	private final UserRepository userRepository;
	private final RoleRepository roleRepository;
	private final DriverRepository driverRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtTokenProvider jwtTokenProvider;
	private final AccountAuditService auditService;

	@Value("${routeiq.oauth2.google.client-id:}")
	private String clientId;

	@Value("${routeiq.oauth2.google.client-secret:}")
	private String clientSecret;

	@Value("${routeiq.oauth2.google.redirect-uri:http://localhost:5173/oauth/google/callback}")
	private String defaultRedirectUri;

	public GoogleOAuthService(
			UserRepository userRepository,
			RoleRepository roleRepository,
			DriverRepository driverRepository,
			PasswordEncoder passwordEncoder,
			JwtTokenProvider jwtTokenProvider,
			AccountAuditService auditService) {
		this.userRepository = userRepository;
		this.roleRepository = roleRepository;
		this.driverRepository = driverRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtTokenProvider = jwtTokenProvider;
		this.auditService = auditService;
	}

	public boolean isConfigured() {
		return clientId != null && !clientId.isBlank();
	}

	public String buildAuthorizationUrl(String redirectUri, String state) {
		if (!isConfigured()) {
			throw new IllegalStateException("Google OAuth is not configured. Set GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET.");
		}
		String effectiveRedirect = (redirectUri != null && !redirectUri.isBlank()) ? redirectUri : defaultRedirectUri;
		return "https://accounts.google.com/o/oauth2/v2/auth"
				+ "?client_id=" + encode(clientId)
				+ "&redirect_uri=" + encode(effectiveRedirect)
				+ "&response_type=code"
				+ "&scope=" + encode("openid email profile")
				+ "&access_type=offline"
				+ "&prompt=select_account"
				+ (state != null && !state.isBlank() ? "&state=" + encode(state) : "");
	}

	@Transactional
	public UserResponse authenticateWithCode(String code, String redirectUri) {
		if (!isConfigured() || clientSecret == null || clientSecret.isBlank()) {
			throw new IllegalStateException("Google OAuth is not configured. Set GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET.");
		}
		String effectiveRedirect = (redirectUri != null && !redirectUri.isBlank()) ? redirectUri : defaultRedirectUri;
		RestClient restClient = RestClient.create();

		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("code", code);
		form.add("client_id", clientId);
		form.add("client_secret", clientSecret);
		form.add("redirect_uri", effectiveRedirect);
		form.add("grant_type", "authorization_code");

		Map<String, Object> tokenResponse = restClient.post()
				.uri("https://oauth2.googleapis.com/token")
				.contentType(MediaType.APPLICATION_FORM_URLENCODED)
				.body(form)
				.retrieve()
				.body(new ParameterizedTypeReference<>() {});

		if (tokenResponse == null || tokenResponse.get("id_token") == null) {
			throw new IllegalArgumentException("Failed to exchange Google authorization code for ID token");
		}
		return authenticateWithIdToken(String.valueOf(tokenResponse.get("id_token")));
	}

	@Transactional
	public UserResponse authenticateWithIdToken(String idToken) {
		if (!isConfigured()) {
			throw new IllegalStateException("Google OAuth is not configured. Set GOOGLE_CLIENT_ID.");
		}
		GoogleProfile profile = verifyGoogleIdToken(idToken);
		return resolveOrCreateUser(profile);
	}

	/**
	 * Verifies an ID token with Google's tokeninfo endpoint and checks audience and email verification.
	 */
	protected GoogleProfile verifyGoogleIdToken(String idToken) {
		if (idToken == null || idToken.isBlank()) {
			throw new IllegalArgumentException("Google ID token is required");
		}
		RestClient restClient = RestClient.create();
		Map<String, Object> claims = restClient.get()
				.uri("https://oauth2.googleapis.com/tokeninfo?id_token={token}", idToken)
				.retrieve()
				.body(new ParameterizedTypeReference<>() {});

		if (claims == null || claims.get("sub") == null || claims.get("email") == null) {
			throw new IllegalArgumentException("Invalid Google token response");
		}
		String aud = String.valueOf(claims.get("aud"));
		if (!clientId.equals(aud)) {
			throw new IllegalArgumentException("Google token audience mismatch");
		}
		boolean emailVerified = "true".equalsIgnoreCase(String.valueOf(claims.get("email_verified")));
		String subject = String.valueOf(claims.get("sub"));
		String email = String.valueOf(claims.get("email")).trim().toLowerCase();
		String name = claims.get("name") != null ? String.valueOf(claims.get("name")) : email;
		return new GoogleProfile(subject, email, emailVerified, name);
	}

	/**
	 * Resolves existing linked user or safely links/creates a CUSTOMER user.
	 * Separated so tests can verify linking, duplicate prevention, and role rules without live Google network calls.
	 */
	@Transactional
	public UserResponse resolveOrCreateUser(GoogleProfile profile) {
		if (profile == null || profile.email() == null || profile.subject() == null) {
			throw new IllegalArgumentException("Incomplete Google profile");
		}
		if (!profile.emailVerified()) {
			throw new IllegalArgumentException("Google email must be verified before linking or signing in");
		}
		String email = profile.email().trim().toLowerCase();
		if (AdminAccount.EMAIL.equalsIgnoreCase(email)) {
			throw new IllegalArgumentException("Admin accounts cannot sign in via Google OAuth");
		}

		User user = userRepository.findByOauthProviderAndOauthSubject("GOOGLE", profile.subject())
				.orElse(null);

		if (user == null) {
			User existingByEmail = userRepository.findByEmailIgnoreCase(email).orElse(null);
			if (existingByEmail != null) {
				if (existingByEmail.getRole() == UserRole.ADMIN) {
					throw new IllegalArgumentException("Admin accounts cannot be linked via Google OAuth");
				}
				if (existingByEmail.getOauthSubject() != null
						&& !existingByEmail.getOauthSubject().equals(profile.subject())) {
					throw new IllegalArgumentException("Account is already linked to a different Google identity");
				}
				existingByEmail.setOauthProvider("GOOGLE");
				existingByEmail.setOauthSubject(profile.subject());
				existingByEmail.setEmailVerified(true);
				user = userRepository.save(existingByEmail);
				auditService.log(user.getId(), user.getUsername(), "OAUTH_LINKED", "USER", user.getId(),
						"Linked verified Google account");
			} else {
				String baseUsername = email.split("@")[0].replaceAll("[^a-zA-Z0-9._-]", "");
				if (baseUsername.length() < 3) baseUsername = "user" + baseUsername;
				if (baseUsername.length() > 40) baseUsername = baseUsername.substring(0, 40);
				String candidate = baseUsername;
				int suffix = 1;
				while (userRepository.existsByUsernameIgnoreCase(candidate)
						|| AdminAccount.USERNAME.equalsIgnoreCase(candidate)) {
					candidate = baseUsername + suffix++;
				}

				User newUser = new User(
						candidate,
						email,
						passwordEncoder.encode(UUID.randomUUID().toString() + "!Aa1"),
						profile.name() != null && !profile.name().isBlank() ? profile.name().trim() : candidate);
				Role customerRole = roleRepository.findByName(UserRole.USER)
						.orElseGet(() -> roleRepository.save(new Role(UserRole.USER)));
				newUser.setRole(customerRole);
				newUser.setOauthProvider("GOOGLE");
				newUser.setOauthSubject(profile.subject());
				newUser.setEmailVerified(true);
				newUser.setAccountStatus("ACTIVE");
				user = userRepository.save(newUser);
				auditService.log(user.getId(), user.getUsername(), "OAUTH_REGISTERED", "USER", user.getId(),
						"Registered new CUSTOMER via Google OAuth");
			}
		}

		if (!user.isEnabled() || "SUSPENDED".equalsIgnoreCase(user.getAccountStatus())) {
			throw new IllegalArgumentException("Account is suspended");
		}

		Driver driver = user.getRole() == UserRole.DRIVER
				? driverRepository.findByUserId(user.getId()).orElse(null)
				: null;
		String token = jwtTokenProvider.generateTokenForUser(user.getUsername());
		return UserResponse.from(user, token, driver);
	}

	private String encode(String value) {
		return URLEncoder.encode(value, StandardCharsets.UTF_8);
	}
}
