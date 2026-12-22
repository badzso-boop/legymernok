package com.legymernok.backend.config;

import com.legymernok.backend.model.auth.Role;
import com.legymernok.backend.model.cadet.Cadet;
import com.legymernok.backend.repository.auth.RoleRepository;
import com.legymernok.backend.repository.cadet.CadetRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

/**
 * Helyi/teszt stackhez: ha a SEED_ADMIN_USERNAME és SEED_ADMIN_PASSWORD be van állítva, induláskor
 * létrehoz egy ROLE_ADMIN felhasználót (Gitea-fiók nélkül). Ha a felhasználó már létezik, nem nyúl hozzá.
 * Élesben ne állítsd be ezeket a változókat.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LocalAdminSeeder {

    private final CadetRepository cadetRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.admin.username:}")
    private String username;

    @Value("${app.seed.admin.password:}")
    private String password;

    @Value("${app.seed.admin.email:}")
    private String email;

    // ApplicationReadyEvent: a DataInitializer (CommandLineRunner) ekkorra már létrehozta a ROLE_ADMIN-t.
    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void seed() {
        if (username.isBlank() || password.isBlank()) {
            return;
        }
        if (cadetRepository.existsByUsername(username)) {
            log.info("Seed admin már létezik: {}", username);
            return;
        }
        Role adminRole = roleRepository.findByName("ROLE_ADMIN")
                .orElseThrow(() -> new IllegalStateException("ROLE_ADMIN nem található"));
        Set<Role> roles = new HashSet<>();
        roles.add(adminRole);

        Cadet admin = Cadet.builder()
                .username(username)
                .email(email.isBlank() ? username + "@legymernok.local" : email)
                .passwordHash(passwordEncoder.encode(password))
                .fullName("Seed Admin")
                .roles(roles)
                .build();
        cadetRepository.save(admin);
        log.warn("Seed admin létrehozva: {} — csak helyi/teszt környezetben használd!", username);
    }
}
