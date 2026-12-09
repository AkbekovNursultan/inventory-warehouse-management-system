package kg.iwu.warehouse.auth;

import java.nio.charset.StandardCharsets;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class InitialAdminBootstrap implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(InitialAdminBootstrap.class);

    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private String password;

    public InitialAdminBootstrap(
            UserRepository users,
            RoleRepository roles,
            PasswordEncoder passwordEncoder,
            @Value("${app.bootstrap.admin-username}") String username,
            @Value("${app.bootstrap.admin-password}") String password) {
        this.users = users;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
        this.username = username.trim();
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        try {
            createInitialAdminIfConfigured();
        } finally {
            // Do not retain the bootstrap credential in this long-lived component after startup.
            password = "";
        }
    }

    private void createInitialAdminIfConfigured() {
        boolean hasUsername = !username.isBlank();
        boolean hasPassword = !password.isBlank();
        if (hasUsername != hasPassword) {
            throw new IllegalStateException("Set both ADMIN_USERNAME and ADMIN_PASSWORD, or leave both empty");
        }
        if (!hasUsername) {
            return;
        }
        if (username.length() < 3 || username.length() > 80) {
            throw new IllegalStateException("ADMIN_USERNAME must contain 3 to 80 characters");
        }
        int passwordBytes = password.getBytes(StandardCharsets.UTF_8).length;
        if (password.length() < 12 || passwordBytes > 72) {
            throw new IllegalStateException("ADMIN_PASSWORD must contain at least 12 characters and at most 72 UTF-8 bytes");
        }
        if (users.count() > 0) {
            log.info("Initial ADMIN bootstrap skipped because users already exist");
            return;
        }

        RoleEntity adminRole = roles.findByName("ADMIN")
                .orElseThrow(() -> new IllegalStateException("ADMIN role is missing from the database"));
        users.save(new UserEntity(username, passwordEncoder.encode(password), Set.of(adminRole)));
        log.info("Created initial ADMIN account '{}' from environment configuration", username);
    }
}
