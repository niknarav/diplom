package ru.diplom.server.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import ru.diplom.server.models.UserEntity;
import ru.diplom.server.models.enums.UserRole;
import ru.diplom.server.repositories.UserRepository;

@Slf4j
@Configuration
@EnableConfigurationProperties(AdminBootstrapProperties.class)
@RequiredArgsConstructor
public class AdminBootstrapRunner implements ApplicationRunner {

    private final AdminBootstrapProperties properties;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!properties.enabled()) {
            log.debug("Admin bootstrap disabled");
            return;
        }
        if (properties.username() == null || properties.password() == null || properties.email() == null) {
            log.warn("Admin bootstrap enabled but username/password/email not fully configured — skipping");
            return;
        }
        if (userRepository.existsByUsername(properties.username())) {
            log.info("Admin bootstrap: user '{}' already exists — skipping", properties.username());
            return;
        }
        UserEntity admin = new UserEntity();
        admin.setUsername(properties.username());
        admin.setEmail(properties.email());
        admin.setPassword(passwordEncoder.encode(properties.password()));
        admin.setDisplayName(properties.displayName() != null ? properties.displayName() : properties.username());
        admin.setRole(UserRole.ADMIN);
        userRepository.save(admin);
        log.warn("Admin bootstrap: created ADMIN user '{}' — CHANGE THE PASSWORD IN PRODUCTION", properties.username());
    }
}
