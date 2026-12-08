package tn.fixmycity.auth.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import tn.fixmycity.auth.model.Role;
import tn.fixmycity.auth.model.User;
import tn.fixmycity.auth.repo.UserRepository;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;

    @Override
    public void run(String... args) {
        if (users.count() > 0) return;
        add("admin@demo.tn", "Platform Administrator", Role.PLATFORM_ADMIN, null, "Tunis");
        add("citizen1@demo.tn", "Amine Trabelsi", Role.CITIZEN, null, "Tunis");
        add("citizen2@demo.tn", "Sarra Mejri", Role.CITIZEN, null, "Tunis");
        add("citizen3@demo.tn", "Yassine Bouzid", Role.CITIZEN, null, "Sfax");
        add("steg.admin@demo.tn", "Hela Jaziri (STEG)", Role.ORGANIZATION_ADMIN, 1L, "Tunis");
        add("sonede.admin@demo.tn", "Walid Khelifi (SONEDE)", Role.ORGANIZATION_ADMIN, 2L, "Tunis");
        add("tt.admin@demo.tn", "Imen Chaabane (Tunisie Telecom)", Role.ORGANIZATION_ADMIN, 3L, "Tunis");
        add("ooredoo.admin@demo.tn", "Nizar Ayari (Ooredoo)", Role.ORGANIZATION_ADMIN, 4L, "Tunis");
        add("commune.admin@demo.tn", "Rim Ouertani (Municipal Services)", Role.ORGANIZATION_ADMIN, 5L, "Tunis");
        add("tt.tech@demo.tn", "Mohamed Gharbi", Role.TECHNICIAN, 3L, "Tunis");
        add("steg.tech@demo.tn", "Karim Ben Salah", Role.TECHNICIAN, 1L, "Tunis");
        log.info("Seeded {} demo users", users.count());
    }

    private void add(String email, String name, Role role, Long org, String gov) {
        User u = new User();
        u.setEmail(email); u.setFullName(name); u.setRole(role); u.setOrganizationId(org); u.setGovernorate(gov);
        u.setPasswordHash(encoder.encode("Demo1234!"));
        users.save(u);
    }
}
