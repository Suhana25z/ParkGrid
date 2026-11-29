package parkgrid.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import parkgrid.entity.AuthProvider;
import parkgrid.entity.Role;
import parkgrid.entity.User;
import parkgrid.repository.UserRepository;

import java.time.LocalDateTime;

@Component
public class AdminInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminInitializer(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {

        String adminEmail = System.getenv().getOrDefault("PARKGRID_ADMIN_EMAIL", "admin@parkgrid.com");
        String adminPassword = System.getenv("PARKGRID_ADMIN_PASSWORD");

        if (adminPassword == null || adminPassword.length() < 12) {
            System.out.println("Admin bootstrap skipped: set PARKGRID_ADMIN_PASSWORD (minimum 12 characters) to create an initial administrator.");
            return;
        }
        if (!userRepository.existsByEmail(adminEmail)) {

            User admin = new User();

            admin.setName("ParkGrid Admin");
            admin.setEmail(adminEmail);

            admin.setPassword(
                    passwordEncoder.encode(adminPassword)
            );

            admin.setRole(Role.ADMIN);
            admin.setProvider(AuthProvider.LOCAL);
            admin.setCreatedAt(LocalDateTime.now());

            userRepository.save(admin);

            System.out.println(
                "========================================"
            );
            System.out.println(
                "ParkGrid ADMIN account created"
            );
            System.out.println(
                "Email: admin@parkgrid.com"
            );
            System.out.println(
                "========================================"
            );
        }
    }
}
