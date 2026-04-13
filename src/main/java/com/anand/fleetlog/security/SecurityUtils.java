package com.anand.fleetlog.security;

import com.anand.fleetlog.domain.AppUser;
import com.anand.fleetlog.domain.UserRole;
import com.anand.fleetlog.web.SessionAuthInterceptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.server.ResponseStatusException;

public final class SecurityUtils {

  private SecurityUtils() {}

  public static AppUser currentUser() {
    var attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
    if (attrs == null) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }
    Object u = attrs.getRequest().getAttribute(SessionAuthInterceptor.CURRENT_USER_REQUEST_ATTR);
    if (!(u instanceof AppUser appUser)) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }
    return appUser;
  }

  public static void requireAdmin(AppUser u) {
    if (u.getRole() != UserRole.ADMIN) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
  }
}
