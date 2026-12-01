package com.logistics.routeiq.config;

import jakarta.servlet.http.HttpServletResponse;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.context.DelegatingSecurityContextRepository;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

	private final JwtAuthFilter jwtAuthFilter;

	@Value("${routeiq.cors.allowed-origins:http://localhost:5173,http://127.0.0.1:5173}")
	private String allowedOriginsRaw;

	public SecurityConfig(JwtAuthFilter jwtAuthFilter) {
		this.jwtAuthFilter = jwtAuthFilter;
	}

	@Bean
	AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
		return configuration.getAuthenticationManager();
	}

	@Bean
	SecurityContextRepository securityContextRepository() {
		return new DelegatingSecurityContextRepository(
				new RequestAttributeSecurityContextRepository(),
				new HttpSessionSecurityContextRepository());
	}

	@Bean
	SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			SecurityContextRepository securityContextRepository) throws Exception {

		http
			.cors(cors -> cors.configurationSource(corsConfigurationSource()))
			.securityContext(security -> security.securityContextRepository(securityContextRepository))
			.csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"))
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
			.addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
			.exceptionHandling(ex -> ex
				.authenticationEntryPoint((req, res, authEx) -> {
					res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
					res.setContentType(MediaType.APPLICATION_JSON_VALUE);
					res.getWriter().write("{\"message\":\"Authentication required\"}");
				})
				.accessDeniedHandler((req, res, accessEx) -> {
					res.setStatus(HttpServletResponse.SC_FORBIDDEN);
					res.setContentType(MediaType.APPLICATION_JSON_VALUE);
					res.getWriter().write("{\"message\":\"You do not have permission to perform this action\"}");
				})
			)
			.authorizeHttpRequests(authorize -> authorize
				// Public auth endpoints
				.requestMatchers("/api/auth/signup", "/api/auth/signup/**",
						"/api/auth/login", "/api/auth/oauth2/**",
						"/api/auth/forgot-password", "/api/auth/reset-password",
						"/error").permitAll()
				.requestMatchers("/api/auth/logout", "/api/auth/refresh").authenticated()
				// Public tracking lookup (read-only, minimized non-PII data)
				.requestMatchers(HttpMethod.GET, "/api/tracking/**").permitAll()
				// Self-service user profile/password endpoints for any authenticated user
				.requestMatchers("/api/users/me", "/api/users/me/**").authenticated()
				// Driver self-service profile endpoints
				.requestMatchers("/api/drivers/me", "/api/drivers/me/**").hasAnyRole("DRIVER", "ADMIN")
				// Admin-only user, driver & vehicle management
				.requestMatchers("/api/admin/**").hasRole("ADMIN")
				.requestMatchers("/api/users/**").hasRole("ADMIN")
				.requestMatchers("/api/drivers/**").hasRole("ADMIN")
				.requestMatchers("/api/vehicles/**").hasRole("ADMIN")
				// Dispatch, clusters, assignments, routes
				.requestMatchers("/api/dispatch/**", "/api/clusters/**").hasRole("ADMIN")
				.requestMatchers(HttpMethod.GET, "/api/assignments/**", "/api/routes/**").hasAnyRole("ADMIN", "DRIVER")
				.requestMatchers("/api/assignments/**", "/api/routes/**").hasRole("ADMIN")
				// Incidents & reassignments (admin decisions restricted to ADMIN)
				.requestMatchers("/api/incidents/*/approve", "/api/incidents/*/reject",
						"/api/incidents/*/review", "/api/incidents/*/resolve",
						"/api/reassignments/*/approve", "/api/reassignments/*/reject").hasRole("ADMIN")
				.requestMatchers("/api/driver-operations/**", "/api/incidents/**", "/api/reassignments/**").hasAnyRole("DRIVER", "ADMIN")
				// Customer & parcel endpoints
				.requestMatchers("/api/customer/**").hasAnyRole("USER", "ADMIN")
				.requestMatchers("/api/parcels/**").hasAnyRole("USER", "ADMIN", "DRIVER")
				// Notifications
				.requestMatchers("/api/notifications/**").authenticated()
				.anyRequest().authenticated()
			);
		return http.build();
	}

	@Bean
	CorsConfigurationSource corsConfigurationSource() {
		CorsConfiguration configuration = new CorsConfiguration();
		List<String> origins = Arrays.stream(allowedOriginsRaw.split(","))
				.map(String::trim)
				.filter(s -> !s.isEmpty())
				.toList();
		configuration.setAllowedOrigins(origins);
		configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		configuration.setAllowedHeaders(List.of("*"));
		configuration.setAllowCredentials(true);
		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/api/**", configuration);
		return source;
	}
}
