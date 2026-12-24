package com.inventory.security.ratelimit;

import com.inventory.security.identity.CurrentUserProvider;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class UserRateLimitFilter extends OncePerRequestFilter {

    private final CurrentUserProvider currentUserProvider;
    private final UserRateLimit userRateLimit;

    protected UserRateLimitFilter(CurrentUserProvider currentUserProvider, UserRateLimit userRateLimit) {
        this.currentUserProvider = currentUserProvider;
        this.userRateLimit = userRateLimit;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getServletPath().equals("/api/v1") && !request.getServletPath().startsWith("/api/v1/");
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull FilterChain filterChain) throws ServletException, IOException {
        String userSubject = currentUserProvider.getCurrentUserSubject();
        boolean tokenConsumed = userRateLimit.tryConsumeToken(userSubject);
        if(tokenConsumed) {
            filterChain.doFilter(request, response);
        } else {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        }
    }
}