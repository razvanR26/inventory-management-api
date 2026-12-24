package com.inventory.security.config;

import org.junit.jupiter.api.Test;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class KeycloakRolesConverterTest {

    private final SecurityConfig securityConfig = new SecurityConfig();
    private final Converter<Jwt, Collection<GrantedAuthority>> converter = securityConfig.keyCloakRolesConverter();

    @Test
    public void mapsClientRolesToAuthoritiesSuccess() {
        Map<String, List<String>> apiMap = Map.of("roles", List.of("ADMIN", "INVENTORY_MANAGER", "VIEWER"));
        Map<String, List<String>> differentMap = Map.of("roles", List.of("MANAGE_ACCOUNT"));
        Map<String, Map<String, List<String>>> resourceAccess = new HashMap<>();
        resourceAccess.put("inventory-api", apiMap);
        resourceAccess.put("account", differentMap);
        Jwt jwt = Jwt.withTokenValue("test-token")
                .claim("resource_access", resourceAccess)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plus(Duration.ofMinutes(5)))
                .header("alg", "none")
                .build();
        Collection<GrantedAuthority> grantedAuthorities = converter.convert(jwt);
        List<String> grantedAuthoritiesList = grantedAuthorities.stream().map(GrantedAuthority::getAuthority).toList();
        assertEquals(3, grantedAuthoritiesList.size());
        assertTrue(grantedAuthoritiesList.contains("ROLE_ADMIN"));
        assertTrue(grantedAuthoritiesList.contains("ROLE_INVENTORY_MANAGER"));
        assertTrue(grantedAuthoritiesList.contains("ROLE_VIEWER"));
        assertFalse(grantedAuthoritiesList.contains("ROLE_MANAGE_ACCOUNT"));
    }

    @Test
    public void mapsClientRolesToAuthoritiesClientDoesNotExist() {
        Map<String, List<String>> differentMap = Map.of("roles", List.of("MANAGE_ACCOUNT"));
        Map<String, Map<String, List<String>>> resourceAccess = new HashMap<>();
        resourceAccess.put("account", differentMap);
        Jwt jwt = Jwt.withTokenValue("test-token")
                .claim("resource_access", resourceAccess)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plus(Duration.ofMinutes(5)))
                .header("alg", "none")
                .build();
        Collection<GrantedAuthority> grantedAuthorities = converter.convert(jwt);
        assertTrue(grantedAuthorities.isEmpty());
    }

    @Test
    public void mapsClientRolesToAuthoritiesClaimDoesNotExist() {
        Jwt jwt = Jwt.withTokenValue("test-token")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plus(Duration.ofMinutes(5)))
                .header("alg", "none")
                .build();
        Collection<GrantedAuthority> grantedAuthorities = converter.convert(jwt);
        assertTrue(grantedAuthorities.isEmpty());
    }
}