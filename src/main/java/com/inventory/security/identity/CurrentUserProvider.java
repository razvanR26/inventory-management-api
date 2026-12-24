package com.inventory.security.identity;

import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
public class CurrentUserProvider {

    public String getCurrentUserSubject() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if(authentication instanceof JwtAuthenticationToken authenticationToken) {
            if(!authenticationToken.isAuthenticated()) {
                throw new AuthenticationCredentialsNotFoundException("There is no authenticated user");
            }
            return authenticationToken.getToken().getSubject();
        }
        throw new AuthenticationCredentialsNotFoundException("There is no authenticated JWT user");
    }
}