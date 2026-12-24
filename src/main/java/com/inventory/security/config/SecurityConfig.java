package com.inventory.security.config;

import com.inventory.security.ratelimit.UserRateLimitFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

import java.util.*;

@Configuration
public class SecurityConfig {

    @Bean
    protected SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationConverter jwtAuthenticationConverter, UserRateLimitFilter userRateLimitFilter) {
        http.authorizeHttpRequests(request -> request
                .requestMatchers("/.well-known/oauth-protected-resource").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/**").hasAnyRole("ADMIN", "INVENTORY_MANAGER", "VIEWER")
                .requestMatchers(HttpMethod.POST, "/api/v1/**").hasAnyRole("ADMIN", "INVENTORY_MANAGER")
                .requestMatchers(HttpMethod.PATCH, "/api/v1/**").hasAnyRole("ADMIN", "INVENTORY_MANAGER")
                .requestMatchers("/actuator/health", "/actuator/health/**").hasRole("ADMIN")
                .requestMatchers("/swagger-ui/**").permitAll()
                .requestMatchers("/swagger-ui.html").permitAll()
                .requestMatchers("/v3/api-docs/**").permitAll()
                .anyRequest().denyAll()
        );
        http.oauth2ResourceServer(oauth2 ->
                oauth2.jwt(jwtConfigurer -> jwtConfigurer.jwtAuthenticationConverter(jwtAuthenticationConverter))
                        .protectedResourceMetadata(resourceMetadata ->
                                resourceMetadata.protectedResourceMetadataCustomizer(customizer ->
                                        customizer.tlsClientCertificateBoundAccessTokens(false)))
        );
        http.addFilterAfter(userRateLimitFilter, AuthorizationFilter.class);
        http.sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
        );
        http.csrf(csrf -> csrf.ignoringRequestMatchers("/api/v1/**"));

        return http.build();
    }

    @Bean
    protected Converter<Jwt, Collection<GrantedAuthority>> keyCloakRolesConverter() {
        return jwt -> {
            Collection<GrantedAuthority> roleList = new HashSet<>();
            Map<String, Object> resourceAccess = jwt.getClaim("resource_access");
            if(resourceAccess == null) {
                return roleList;
            }
            if(resourceAccess.get("inventory-api") instanceof Map<?, ?> clientAccess) {
                if(clientAccess.get("roles") instanceof List<?> roles) {
                    for(Object role: roles) {
                        if(role instanceof String roleName) {
                            roleList.add(new SimpleGrantedAuthority("ROLE_" + roleName));
                        }
                    }
                }
            }
            return roleList;
        };
    }

    @Bean
    protected JwtAuthenticationConverter authenticationConverter(Converter<Jwt, Collection<GrantedAuthority>> keyCloakRolesConverter) {
        JwtAuthenticationConverter authenticationConverter = new JwtAuthenticationConverter();
        authenticationConverter.setJwtGrantedAuthoritiesConverter(keyCloakRolesConverter);
        return authenticationConverter;
    }

    @Bean
    protected FilterRegistrationBean<UserRateLimitFilter> userRateLimitFilterRegistration(UserRateLimitFilter userRateLimitFilter) {
        FilterRegistrationBean<UserRateLimitFilter> registrationBean = new FilterRegistrationBean<>();
        registrationBean.setFilter(userRateLimitFilter);
        registrationBean.setEnabled(false);
        return registrationBean;
    }
}