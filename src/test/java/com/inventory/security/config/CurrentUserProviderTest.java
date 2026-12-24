package com.inventory.security.config;

import com.inventory.security.identity.CurrentUserProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class CurrentUserProviderTest {

    private final CurrentUserProvider currentUserProvider = new CurrentUserProvider();

    @AfterEach
    public void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void getCurrentUserSubjectSuccess() {
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("Test", "test")
                .subject("test")
                .build();
        JwtAuthenticationToken jwtAuthenticationToken = new JwtAuthenticationToken(jwt, List.of());
        SecurityContextHolder.getContext().setAuthentication(jwtAuthenticationToken);
        String userSub = currentUserProvider.getCurrentUserSubject();
        assertEquals("test", userSub);
    }

    @Test
    public void getCurrentUserSubjectUnauthenticatedToken() {
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("test", "test")
                .subject("test")
                .build();
        JwtAuthenticationToken jwtAuthenticationToken = new JwtAuthenticationToken(jwt);
        SecurityContextHolder.getContext().setAuthentication(jwtAuthenticationToken);
        assertThrows(AuthenticationCredentialsNotFoundException.class, currentUserProvider::getCurrentUserSubject);
    }

    @Test
    public void getCurrentUserSubjectNoAuthentication() {
        assertThrows(AuthenticationCredentialsNotFoundException.class, currentUserProvider::getCurrentUserSubject);
    }

    @Test
    public void getCurrentUserSubjectDifferentTokenAuthentication() {
        UsernamePasswordAuthenticationToken usernamePasswordAuthenticationToken = new UsernamePasswordAuthenticationToken("test", "test", List.of());
        SecurityContextHolder.getContext().setAuthentication(usernamePasswordAuthenticationToken);
        assertThrows(AuthenticationCredentialsNotFoundException.class, currentUserProvider::getCurrentUserSubject);
    }
}