package com.randombank.onboarding.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthInterceptor implements HandlerInterceptor {

    public static final String AUTHENTICATED_USERNAME_ATTR = "authenticatedUsername";

    private final JwtService jwtService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        String username = jwtService.validateAndExtractUsername(authHeader);
        request.setAttribute(AUTHENTICATED_USERNAME_ATTR, username);
        log.debug("Authenticated request {} {} for user='{}'", request.getMethod(), request.getRequestURI(), username);
        return true;
    }
}