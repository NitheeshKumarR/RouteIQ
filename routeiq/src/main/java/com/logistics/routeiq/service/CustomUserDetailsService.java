package com.logistics.routeiq.service;

import com.logistics.routeiq.config.AdminAccount;
import com.logistics.routeiq.model.User;
import com.logistics.routeiq.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;

	public CustomUserDetailsService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	public UserDetails loadUserByUsername(String identifier) throws UsernameNotFoundException {
		if (AdminAccount.USERNAME.equalsIgnoreCase(identifier) || AdminAccount.EMAIL.equalsIgnoreCase(identifier)) {
			return org.springframework.security.core.userdetails.User.withUsername(AdminAccount.USERNAME)
					.password(passwordEncoder.encode(AdminAccount.getPassword()))
					.authorities("ROLE_ADMIN")
					.build();
		}

		User user = userRepository.findByUsernameIgnoreCase(identifier)
				.or(() -> userRepository.findByEmailIgnoreCase(identifier))
				.orElseThrow(() -> new UsernameNotFoundException("Invalid username or password"));

		boolean suspended = !user.isEnabled() || "SUSPENDED".equalsIgnoreCase(user.getAccountStatus());

		return org.springframework.security.core.userdetails.User.withUsername(user.getUsername())
				.password(user.getPasswordHash())
				.authorities("ROLE_" + user.getRole().name())
				.disabled(suspended)
				.build();
	}
}
