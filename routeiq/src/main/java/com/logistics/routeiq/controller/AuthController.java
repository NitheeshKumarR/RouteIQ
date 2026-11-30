package com.logistics.routeiq.controller;
import com.logistics.routeiq.config.AdminAccount;
import com.logistics.routeiq.dto.LoginRequest;
import com.logistics.routeiq.dto.SignupRequest;
import com.logistics.routeiq.dto.UserResponse;
import com.logistics.routeiq.model.UserRole;
import com.logistics.routeiq.repository.UserRepository;
import com.logistics.routeiq.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PostMapping;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthService authService;
	private final UserRepository userRepository;
	private final AuthenticationManager authenticationManager;
	private final SecurityContextRepository securityContextRepository;

	public AuthController(
			AuthService authService,
			UserRepository userRepository,
			AuthenticationManager authenticationManager,
			SecurityContextRepository securityContextRepository) {
		this.authService = authService;
		this.userRepository = userRepository;
		this.authenticationManager = authenticationManager;
		this.securityContextRepository = securityContextRepository;
	}

	@PostMapping("/signup")
	public ResponseEntity<UserResponse> signup(@Valid @RequestBody SignupRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
	}

	@PostMapping("/logout")
	public ResponseEntity<Map<String, String>> logout(HttpServletRequest httpRequest) {
		SecurityContextHolder.clearContext();
		HttpSession session = httpRequest.getSession(false);
		if (session != null) {
			session.invalidate();
		}
		return ResponseEntity.ok(Map.of("message", "Logged out"));
	}

	@PostMapping("/login")
	public UserResponse login(
			@Valid @RequestBody LoginRequest request,
			HttpServletRequest httpRequest,
			HttpServletResponse httpResponse) {
		Authentication authentication = authenticationManager.authenticate(
				UsernamePasswordAuthenticationToken.unauthenticated(request.identifier(), request.password()));
		UserRole requestedRole = request.role();
		if (requestedRole != null && !isRoleAllowed(authentication.getName(), requestedRole)) {
			throw new org.springframework.security.authentication.BadCredentialsException(
					"Invalid credentials for the selected account type");
		}
		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(authentication);
		SecurityContextHolder.setContext(context);
		securityContextRepository.saveContext(context, httpRequest, httpResponse);

		if (AdminAccount.USERNAME.equalsIgnoreCase(authentication.getName())) {
			return new UserResponse(0L, AdminAccount.USERNAME, AdminAccount.EMAIL, AdminAccount.DISPLAY_NAME,
					UserRole.ADMIN);
		}
		return UserResponse.from(userRepository.findByUsernameIgnoreCase(authentication.getName())
				.orElseThrow(() -> new IllegalStateException("Authenticated user no longer exists")));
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
