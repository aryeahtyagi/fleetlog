package com.anand.fleetlog.config;

import com.anand.fleetlog.domain.AppUser;
import com.anand.fleetlog.domain.UserRole;
import com.anand.fleetlog.repo.AppUserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Runs after {@link DataSeed}. Ensures an {@code admin} user exists (e.g. if the DB had users but no
 * admin). Optionally re-hashes the admin password when {@code fleetlog.admin-password-reset} is set
 * (use once if login fails due to an old or non-BCrypt hash, then clear the property).
 */
@Component
@Order(1)
public class AdminAccountMaintenance implements CommandLineRunner {

  private static final String DEFAULT_ADMIN_PASSWORD = "admin123";

  private final AppUserRepository userRepository;
  private final PasswordEncoder passwordEncoder;

  @Value("${fleetlog.admin-password-reset:}")
  private String adminPasswordReset;

  public AdminAccountMaintenance(AppUserRepository userRepository, PasswordEncoder passwordEncoder) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
  }

  @Override
  public void run(String... args) {
    var adminOpt = userRepository.findByLoginId("admin");
    String plain =
        (adminPasswordReset != null && !adminPasswordReset.isBlank())
            ? adminPasswordReset.trim()
            : DEFAULT_ADMIN_PASSWORD;

    if (adminOpt.isEmpty()) {
      userRepository.save(
          new AppUser(
              "admin",
              passwordEncoder.encode(plain),
              "Admin",
              UserRole.ADMIN,
              "#bf4e0a"));
      return;
    }

    if (adminPasswordReset != null && !adminPasswordReset.isBlank()) {
      AppUser admin = adminOpt.get();
      admin.setPasswordHash(passwordEncoder.encode(adminPasswordReset.trim()));
      userRepository.save(admin);
    }
  }
}
