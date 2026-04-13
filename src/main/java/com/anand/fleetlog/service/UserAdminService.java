package com.anand.fleetlog.service;

import com.anand.fleetlog.domain.AppUser;
import com.anand.fleetlog.domain.UserRole;
import com.anand.fleetlog.repo.AppUserRepository;
import com.anand.fleetlog.security.SecurityUtils;
import com.anand.fleetlog.web.dto.UserRowDto;
import com.anand.fleetlog.web.dto.UserUpsertRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class UserAdminService {

  private static final String[] COLORS = {
    "#bf4e0a", "#1059a0", "#2d6a10", "#a06010", "#922828", "#4a2d8f", "#0f7a6e"
  };

  private static final int MAX_EMPLOYEES = 6;

  private final AppUserRepository userRepository;
  private final PasswordEncoder passwordEncoder;

  public UserAdminService(AppUserRepository userRepository, PasswordEncoder passwordEncoder) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
  }

  @Transactional(readOnly = true)
  public List<UserRowDto> listUsers() {
    SecurityUtils.requireAdmin(SecurityUtils.currentUser());
    return userRepository.findAll().stream()
        .map(
            u ->
                new UserRowDto(
                    u.getId(),
                    u.getLoginId(),
                    u.getName(),
                    u.getRole() == UserRole.ADMIN ? "admin" : "employee",
                    u.getColor()))
        .toList();
  }

  @Transactional
  public UserRowDto createEmployee(UserUpsertRequest req) {
    SecurityUtils.requireAdmin(SecurityUtils.currentUser());
    if (userRepository.countByRole(UserRole.EMPLOYEE) >= MAX_EMPLOYEES) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Max employees reached");
    }
    var lid = req.loginId().trim();
    if (userRepository.findByLoginId(lid).isPresent()) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Login ID in use");
    }
    long n = userRepository.count();
    var color = COLORS[(int) (n % COLORS.length)];
    var u =
        new AppUser(
            lid,
            passwordEncoder.encode(req.password()),
            req.name().trim(),
            UserRole.EMPLOYEE,
            color);
    userRepository.save(u);
    return new UserRowDto(
        u.getId(), u.getLoginId(), u.getName(), "employee", u.getColor());
  }

  @Transactional
  public UserRowDto updateEmployee(long id, UserUpsertRequest req) {
    SecurityUtils.requireAdmin(SecurityUtils.currentUser());
    var u =
        userRepository
            .findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    if (u.getRole() == UserRole.ADMIN) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot edit admin here");
    }
    var lid = req.loginId().trim();
    userRepository
        .findByLoginId(lid)
        .filter(other -> !other.getId().equals(id))
        .ifPresent(
            x -> {
              throw new ResponseStatusException(HttpStatus.CONFLICT, "Login ID in use");
            });
    u.setName(req.name().trim());
    u.setLoginId(lid);
    u.setPasswordHash(passwordEncoder.encode(req.password()));
    userRepository.save(u);
    return new UserRowDto(
        u.getId(), u.getLoginId(), u.getName(), "employee", u.getColor());
  }

  @Transactional
  public void deleteEmployee(long id) {
    SecurityUtils.requireAdmin(SecurityUtils.currentUser());
    var u =
        userRepository
            .findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    if (u.getRole() == UserRole.ADMIN) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot delete admin");
    }
    userRepository.delete(u);
  }
}
