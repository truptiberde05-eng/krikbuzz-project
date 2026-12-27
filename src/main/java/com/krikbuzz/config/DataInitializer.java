package com.krikbuzz.config;

import com.krikbuzz.entity.Role;
import com.krikbuzz.entity.User;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.repository.UserRepository;
import com.krikbuzz.service.CommentaryService;
import com.krikbuzz.service.SimulatorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;

/** Startup jobs: create the admin account, finish pending commentary, start the demo match. */
@Component
public class DataInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private final UserRepository users;
    private final MatchRepository matches;
    private final PasswordEncoder encoder;
    private final SimulatorService simulator;
    private final CommentaryService commentary;
    private final String adminEmail;
    private final String adminPassword;
    private final boolean autoStart;

    public DataInitializer(UserRepository users, MatchRepository matches, PasswordEncoder encoder,
                           SimulatorService simulator, CommentaryService commentary,
                           @Value("${app.admin.email}") String adminEmail,
                           @Value("${app.admin.password:}") String adminPassword,
                           @Value("${app.simulator.auto-start:true}") boolean autoStart) {
        this.users = users;
        this.matches = matches;
        this.encoder = encoder;
        this.simulator = simulator;
        this.commentary = commentary;
        this.adminEmail = adminEmail.toLowerCase(Locale.ROOT);
        this.adminPassword = adminPassword;
        this.autoStart = autoStart;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (adminPassword.length() < 8) {
            log.warn("ADMIN_PASSWORD is not set (min 8 characters), so no admin account was created");
        } else if (!users.existsByEmail(adminEmail)) {
            users.save(new User("admin", adminEmail, encoder.encode(adminPassword), Role.ADMIN));
            log.info("Admin account created for {}", adminEmail);
        }
        commentary.backfill();
        if (autoStart) {
            matches.findAll().stream().filter(m -> m.getId().equals("demo") || m.getStatus().equals("LIVE"))
                    .forEach(m -> simulator.start(m.getId(), null));
        }
    }
}
