package com.anand.fleetlog.web;

import com.anand.fleetlog.domain.AppUser;
import com.anand.fleetlog.repo.AppUserRepository;
import com.anand.fleetlog.security.SecurityUtils;
import com.anand.fleetlog.web.dto.LoginRequest;
import com.anand.fleetlog.web.dto.SessionUserDto;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

  private final AppUserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final ApiMapper apiMapper;

  public AuthController(
      AppUserRepository userRepository, PasswordEncoder passwordEncoder, ApiMapper apiMapper) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
    this.apiMapper = apiMapper;
  }

  @PostMapping("/login")
  public SessionUserDto login(@Valid @RequestBody LoginRequest req, HttpServletRequest request) {
    AppUser user =
        userRepository
            .findByLoginId(req.loginId().trim())
            .filter(u -> passwordEncoder.matches(req.password(), u.getPasswordHash()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));
    HttpSession session = request.getSession(true);
    session.setAttribute(SessionAuthInterceptor.SESSION_USER_ID, user.getId());
    return apiMapper.toSession(user);
  }

  @PostMapping("/logout")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void logout(HttpServletRequest request) {
    HttpSession session = request.getSession(false);
    if (session != null) {
      session.invalidate();
    }
  }

  @GetMapping("/me")
  public SessionUserDto me() {
    return apiMapper.toSession(SecurityUtils.currentUser());
  }
}
