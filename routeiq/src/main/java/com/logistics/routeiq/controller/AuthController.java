package com.logistics.routeiq.controller;

import com.logistics.routeiq.config.AdminAccount;
import com.logistics.routeiq.config.JwtAuthFilter;
import com.logistics.routeiq.config.JwtTokenProvider;
import com.logistics.routeiq.dto.LoginRequest;
import com.logistics.routeiq.dto.SignupRequest;
import com.logistics.routeiq.dto.UserResponse;
import com.logistics.routeiq.model.Driver;
import com.logistics.routeiq.model.User;
import com.logistics.routeiq.model.UserRole;
import com.logistics.routeiq.repository.DriverRepository;
import com.logistics.routeiq.repository.UserRepository;
import com.logistics.routeiq.service.AuthService;
import com.logistics.routeiq.service.GoogleOAuthService;
import com.logistics.routeiq.service.LoginAttemptService;
import com.logistics.routeiq.service.TokenRevocationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthService authService;
	private final UserRepository userRepository;
	private final DriverRepository driverRepository;
	private final AuthenticationManager authenticationManager;
	private final SecurityContextRepository securityContextRepository;
	private final JwtTokenProvider jwtTokenProvider;
	private final TokenRevocationService tokenRevocationService;
	private final LoginAttemptService loginAttemptService;
	private final GoogleOAuthService googleOAuthService;

	public AuthController(
			AuthService authService,
			UserRepository userRepository,
			DriverRepository driverRepository,
			AuthenticationManager authenticationManager,
			SecurityContextRepository securityContextRepository,
			JwtTokenProvider jwtTokenProvider,
			TokenRevocationService tokenRevocationService,
			LoginAttemptService loginAttemptService,
			GoogleOAuthService googleOAuthService) {
		this.authService = authService;
		this.userRepository = userRepository;
		this.driverRepository = driverRepository;
		this.authenticationManager = authenticationManager;
		this.securityContextRepository = securityContextRepository;
		this.jwtTokenProvider = jwtTokenProvider;
		this.tokenRevocationService = tokenRevocationService;
		this.loginAttemptService = loginAttemptService;
		this.googleOAuthService = googleOAuthService;
	}

	@PostMapping("/signup")
	public ResponseEntity<UserResponse> signup(@Valid @RequestBody SignupRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
	}

	@PostMapping("/signup/customer")
	public ResponseEntity<UserResponse> signupCustomer(@Valid @RequestBody SignupRequest request) {
		SignupRequest customerRequest = new SignupRequest(
				request.username(), request.email(), request.password(),
				request.displayName(), UserRole.USER,
				null, request.phoneNumber(), request.address(), null, null);
		return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(customerRequest));
	}

	@PostMapping("/signup/driver")
	public ResponseEntity<UserResponse> signupDriver(@Valid @RequestBody SignupRequest request) {
		SignupRequest driverRequest = new SignupRequest(
				request.username(), request.email(), request.password(),
				request.displayName(), UserRole.DRIVER,
				request.licenseNumber(), request.phoneNumber(), request.address(),
				request.emergencyContact(), request.licenseExpiryDate());
		return ResponseEntity.status(HttpStatus.CREATED).body(authService.registerDriver(driverRequest, driverRequest));
	}

	@PostMapping("/login")
	public UserResponse login(
			@Valid @RequestBody LoginRequest request,
			HttpServletRequest httpRequest,
			HttpServletResponse httpResponse) {

		String rateLimitKey = request.identifier().trim().toLowerCase() + "|" + httpRequest.getRemoteAddr();
		if (loginAttemptService.isBlocked(rateLimitKey)) {
			throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
					"Too many failed login attempts. Please wait a few minutes and try again.");
		}

		Authentication authentication;
		try {
			authentication = authenticationManager.authenticate(
					UsernamePasswordAuthenticationToken.unauthenticated(request.identifier(), request.password()));
		} catch (AuthenticationException ex) {
			loginAttemptService.recordFailure(rateLimitKey);
			throw ex;
		}

		UserRole requestedRole = request.role();
		if (requestedRole != null && !isRoleAllowed(authentication.getName(), requestedRole)) {
			loginAttemptService.recordFailure(rateLimitKey);
			throw new BadCredentialsException("Invalid credentials for the selected account type");
		}

		loginAttemptService.clear(rateLimitKey);

		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(authentication);
		SecurityContextHolder.setContext(context);
		securityContextRepository.saveContext(context, httpRequest, httpResponse);

		String token = jwtTokenProvider.generateTokenForUser(authentication.getName());

		if (AdminAccount.USERNAME.equalsIgnoreCase(authentication.getName())) {
			return UserResponse.admin(token);
		}
		User user = userRepository.findByUsernameIgnoreCase(authentication.getName())
				.orElseThrow(() -> new IllegalStateException("Authenticated user no longer exists"));
		Driver driver = user.getRole() == UserRole.DRIVER
				? driverRepository.findByUserId(user.getId()).orElse(null)
				: null;
		return UserResponse.from(user, token, driver);
	}

	@PostMapping("/refresh")
	public ResponseEntity<UserResponse> refresh(Authentication authentication, HttpServletRequest request) {
		if (authentication == null || !authentication.isAuthenticated()) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
		}
		String oldToken = JwtAuthFilter.extractToken(request);
		if (oldToken != null) {
			tokenRevocationService.revokeToken(oldToken);
		}
		String newToken = jwtTokenProvider.generateTokenForUser(authentication.getName());
		if (AdminAccount.USERNAME.equalsIgnoreCase(authentication.getName())) {
			return ResponseEntity.ok(UserResponse.admin(newToken));
		}
		User user = userRepository.findByUsernameIgnoreCase(authentication.getName())
				.orElseThrow(() -> new IllegalStateException("Authenticated user no longer exists"));
		Driver driver = user.getRole() == UserRole.DRIVER
				? driverRepository.findByUserId(user.getId()).orElse(null)
				: null;
		return ResponseEntity.ok(UserResponse.from(user, newToken, driver));
	}

	@PostMapping("/logout")
	public ResponseEntity<Map<String, String>> logout(HttpServletRequest httpRequest) {
		String token = JwtAuthFilter.extractToken(httpRequest);
		if (token != null) {
			tokenRevocationService.revokeToken(token);
		}
		SecurityContextHolder.clearContext();
		HttpSession session = httpRequest.getSession(false);
		if (session != null) {
			session.invalidate();
		}
		return ResponseEntity.ok(Map.of("message", "Logged out"));
	}

	@GetMapping("/oauth2/google/url")
	public ResponseEntity<Map<String, Object>> googleAuthUrl(
			@RequestParam(required = false) String redirectUri,
			@RequestParam(required = false) String state) {
		if (!googleOAuthService.isConfigured()) {
			return ResponseEntity.ok(Map.of(
					"configured", false,
					"message", "Google OAuth is not configured. Set GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET."));
		}
		return ResponseEntity.ok(Map.of(
				"configured", true,
				"authUrl", googleOAuthService.buildAuthorizationUrl(redirectUri, state)));
	}

	@PostMapping("/oauth2/google")
	public ResponseEntity<UserResponse> googleAuth(
			@RequestBody Map<String, String> payload,
			HttpServletRequest httpRequest,
			HttpServletResponse httpResponse) {
		if (!googleOAuthService.isConfigured()) {
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"Google OAuth is not configured on the server. Set GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET.");
		}
		UserResponse response;
		if (payload.containsKey("idToken") && payload.get("idToken") != null && !payload.get("idToken").isBlank()) {
			response = googleOAuthService.authenticateWithIdToken(payload.get("idToken"));
		} else if (payload.containsKey("code") && payload.get("code") != null && !payload.get("code").isBlank()) {
			response = googleOAuthService.authenticateWithCode(payload.get("code"), payload.get("redirectUri"));
		} else {
			throw new IllegalArgumentException("Either code or idToken is required");
		}

		// Establish session security context as well for hybrid clients
		if (response.username() != null) {
			User user = userRepository.findByUsernameIgnoreCase(response.username()).orElse(null);
			if (user != null) {
				var auth = UsernamePasswordAuthenticationToken.authenticated(
						user.getUsername(), null,
						java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority(
								"ROLE_" + user.getRole().name())));
				SecurityContext context = SecurityContextHolder.createEmptyContext();
				context.setAuthentication(auth);
				SecurityContextHolder.setContext(context);
				securityContextRepository.saveContext(context, httpRequest, httpResponse);
			}
		}
		return ResponseEntity.ok(response);
	}

	@PostMapping("/forgot-password")
	public ResponseEntity<Map<String, String>> forgotPassword(@RequestBody Map<String, String> payload) {
		authService.createPasswordResetToken(payload.get("email"));
		return ResponseEntity.ok(Map.of(
				"message", "If an eligible account matches that email, a password reset request has been recorded. Email delivery requires SMTP configuration."));
	}

	@PostMapping("/reset-password")
	public ResponseEntity<Map<String, String>> resetPassword(@RequestBody Map<String, String> payload) {
		authService.resetPassword(payload.get("token"), payload.get("newPassword"));
		return ResponseEntity.ok(Map.of("message", "Password has been reset successfully"));
	}

	private boolean isRoleAllowed(String authenticatedUsername, UserRole requestedRole) {
		if (AdminAccount.USERNAME.equalsIgnoreCase(authenticatedUsername)) {
			return requestedRole == UserRole.ADMIN;
		}
		return userRepository.findByUsernameIgnoreCase(authenticatedUsername)
				.map(user -> user.getRole() == requestedRole)
				.orElse(false);
	}
}
