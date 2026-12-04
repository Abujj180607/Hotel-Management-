package com.hotel.management.security;

import com.hotel.management.entity.User;
import com.hotel.management.enums.UserRole;
import com.hotel.management.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdminBootstrapRunner implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

	private final UserRepository userRepository;
	private final Environment environment;

	public AdminBootstrapRunner(UserRepository userRepository, Environment environment) {
		this.userRepository = userRepository;
		this.environment = environment;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		if (userRepository.existsByRole(UserRole.ADMIN)) {
			return;
		}

		String username = environment.getProperty("ADMIN_BOOTSTRAP_USERNAME");
		String password = environment.getProperty("ADMIN_BOOTSTRAP_PASSWORD");

		if (username == null || username.isBlank() || password == null || password.isBlank()) {
			log.info("No ADMIN user exists and ADMIN_BOOTSTRAP_USERNAME / ADMIN_BOOTSTRAP_PASSWORD are not set; skipping admin bootstrap.");
			return;
		}

		String normalizedUsername = username.trim();
		if (userRepository.existsByUsername(normalizedUsername)) {
			log.warn("Bootstrap admin username '{}' already exists; skipping admin creation.", normalizedUsername);
			return;
		}

		User admin = new User(normalizedUsername, password, UserRole.ADMIN);
		userRepository.save(admin);
		log.info("Initial ADMIN user '{}' created via bootstrap.", normalizedUsername);
	}
}
