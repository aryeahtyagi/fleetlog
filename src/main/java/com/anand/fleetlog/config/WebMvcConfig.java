package com.anand.fleetlog.config;

import com.anand.fleetlog.web.SessionAuthInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

  private final SessionAuthInterceptor sessionAuthInterceptor;

  public WebMvcConfig(SessionAuthInterceptor sessionAuthInterceptor) {
    this.sessionAuthInterceptor = sessionAuthInterceptor;
  }

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    registry
        .addInterceptor(sessionAuthInterceptor)
        .addPathPatterns("/api/**")
        .excludePathPatterns("/api/auth/login", "/api/auth/logout");
  }
}
