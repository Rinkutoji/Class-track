package com.classtrack.config;

import com.classtrack.entity.User;
import com.classtrack.entity.enums.Role;
import com.classtrack.repository.UserRepository;
import com.classtrack.validation.PasswordRules;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Creates the first ADMIN from environment variables. Does nothing once one exists. */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final String username;
    private final String password;

    public AdminBootstrap(UserRepository users, PasswordEncoder passwords,
                          @Value("${app.bootstrap.admin-username}") String username,
                          @Value("${app.bootstrap.admin-initial-password}") String password) {
        this.users = users;
        this.passwords = passwords;
        this.username = username;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.existsByRole(Role.ADMIN)) {
            return;
        }
        if (username.isBlank() || password.isBlank()) {
            log.warn("No ADMIN account yet. Set ADMIN_USERNAME and ADMIN_INITIAL_PASSWORD and restart");
            return;
        }
        if (!username.matches("[A-Za-z0-9._-]{3,50}") || !PasswordRules.isStrong(password)) {
            throw new IllegalStateException("ADMIN_USERNAME needs 3-50 letters, digits, dot, dash or "
                    + "underscore. ADMIN_INITIAL_PASSWORD needs 8+ characters with a letter and a digit");
        }
        User admin = new User();
        admin.setUsername(username);
        admin.setPasswordHash(passwords.encode(password));
        admin.setFullName("Administrator");
        admin.setRole(Role.ADMIN);
        users.save(admin);
        log.info("Created the first ADMIN account '{}'", username);
    }
}
