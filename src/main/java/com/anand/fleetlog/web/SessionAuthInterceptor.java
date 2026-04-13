package com.anand.fleetlog.web;

import com.anand.fleetlog.domain.AppUser;
import com.anand.fleetlog.repo.AppUserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/** Sets {@link #CURRENT_USER_REQUEST_ATTR} from the HTTP session after loading the user from the DB. */
@Component
public class SessionAuthInterceptor implements HandlerInterceptor {

  public static final String SESSION_USER_ID = "fleetlog.userId";
  public static final String CURRENT_USER_REQUEST_ATTR = "fleetlog.currentUser";

  private final AppUserRepository userRepository;

  public SessionAuthInterceptor(AppUserRepository userRepository) {
    this.userRepository = userRepository;
  }

  @Override
  public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
    HttpSession session = request.getSession(false);
    if (session == null) {
      response.setStatus(HttpStatus.UNAUTHORIZED.value());
      return false;
    }
    Object raw = session.getAttribute(SESSION_USER_ID);
    if (!(raw instanceof Long userId)) {
      response.setStatus(HttpStatus.UNAUTHORIZED.value());
      return false;
    }
    AppUser user = userRepository.findById(userId).orElse(null);
    if (user == null) {
      session.invalidate();
      response.setStatus(HttpStatus.UNAUTHORIZED.value());
      return false;
    }
    request.setAttribute(CURRENT_USER_REQUEST_ATTR, user);
    return true;
  }
}
