package com.inventory.security.config;

import com.inventory.common.jackson.PatchFieldDeserializerProvider;
import com.inventory.product.controller.ProductController;
import com.inventory.product.service.ProductService;
import com.inventory.security.identity.CurrentUserProvider;
import com.inventory.security.ratelimit.UserRateLimit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ActiveProfiles("test")
@WebMvcTest({ProductController.class, ActuatorControllerTest.class})
@Import({PatchFieldDeserializerProvider.class, SecurityConfig.class})
public class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private CurrentUserProvider currentUserProvider;

    @MockitoBean
    private UserRateLimit userRateLimit;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private final SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor adminUser = SecurityMockMvcRequestPostProcessors.jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    private final SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor managerUser = SecurityMockMvcRequestPostProcessors.jwt().authorities(new SimpleGrantedAuthority("ROLE_INVENTORY_MANAGER"));
    private final SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor viewerUser = SecurityMockMvcRequestPostProcessors.jwt().authorities(new SimpleGrantedAuthority("ROLE_VIEWER"));

    @Test
    public void unauthenticatedRequestIsRejected() throws Exception {
        mockMvc.perform(get("/api/v1/products")).andExpect(status().isUnauthorized());
    }

    @Test
    public void viewerCanAccessGetEndpoints() throws Exception {
        when(currentUserProvider.getCurrentUserSubject()).thenReturn("test");
        when(userRateLimit.tryConsumeToken("test")).thenReturn(true);
        mockMvc.perform(get("/api/v1/products").servletPath("/api/v1/products").with(viewerUser)).andExpect(status().isOk());
        verify(currentUserProvider).getCurrentUserSubject();
    }

    @Test
    public void otherRolesCanAccessGetEndpoints() throws Exception {
        when(currentUserProvider.getCurrentUserSubject()).thenReturn("test");
        when(userRateLimit.tryConsumeToken("test")).thenReturn(true);
        mockMvc.perform(get("/api/v1/products").servletPath("/api/v1/products").with(managerUser)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/products").servletPath("/api/v1/products").with(adminUser)).andExpect(status().isOk());
        verify(currentUserProvider, times(2)).getCurrentUserSubject();
        verify(userRateLimit, times(2)).tryConsumeToken("test");
    }

    @Test
    public void adminAndManagerCanAccessPostEndpoints() throws Exception {
        when(currentUserProvider.getCurrentUserSubject()).thenReturn("test");
        when(userRateLimit.tryConsumeToken("test")).thenReturn(true);
        mockMvc.perform(post("/api/v1/products/1/deactivate").servletPath("/api/v1/products/1/deactivate").with(adminUser)).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/products/2/deactivate").servletPath("/api/v1/products/2/deactivate").with(managerUser)).andExpect(status().isOk());
        verify(currentUserProvider, times(2)).getCurrentUserSubject();
        verify(userRateLimit, times(2)).tryConsumeToken("test");
    }

    @Test
    public void adminAndManagerCanAccessPatchEndpoints() throws Exception {
        when(currentUserProvider.getCurrentUserSubject()).thenReturn("test");
        when(userRateLimit.tryConsumeToken("test")).thenReturn(true);
        mockMvc.perform(patch("/api/v1/products/1").servletPath("/api/v1/products/1")
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"test\"}").with(adminUser))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/v1/products/2").servletPath("/api/v1/products/2")
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"test\"}").with(managerUser))
                .andExpect(status().isOk());
        verify(currentUserProvider, times(2)).getCurrentUserSubject();
        verify(userRateLimit, times(2)).tryConsumeToken("test");
    }

    @Test
    public void viewerCannotAccessPostPatchEndpoints() throws Exception {
        when(currentUserProvider.getCurrentUserSubject()).thenReturn("test");
        when(userRateLimit.tryConsumeToken("test")).thenReturn(true);
        mockMvc.perform(post("/api/v1/products/1/deactivate").servletPath("/api/v1/products/1/deactivate").with(viewerUser)).andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/v1/products/1").servletPath("/api/v1/products/1").with(viewerUser)).andExpect(status().isForbidden());
        verifyNoInteractions(currentUserProvider);
        verifyNoInteractions(userRateLimit);
    }

    @Test
    public void rolesCannotAccessPutEndpoints() throws Exception {
        mockMvc.perform(put("/api/v1/products").servletPath("/api/v1/products").with(adminUser)).andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/products").servletPath("/api/v1/products").with(managerUser)).andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/products").servletPath("/api/v1/products").with(viewerUser)).andExpect(status().isForbidden());
        verifyNoInteractions(currentUserProvider);
        verifyNoInteractions(userRateLimit);
    }

    @Test
    public void rolesCannotAccessDeleteEndpoints() throws Exception {
        mockMvc.perform(delete("/api/v1/products").servletPath("/api/v1/products").with(adminUser)).andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/v1/products").servletPath("/api/v1/products").with(managerUser)).andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/v1/products").servletPath("/api/v1/products").with(viewerUser)).andExpect(status().isForbidden());
        verifyNoInteractions(currentUserProvider);
        verifyNoInteractions(userRateLimit);
    }

    @Test
    public void unauthenticatedCanAccessOAuthProtectedResourceMetadataEndpoint() throws Exception {
        mockMvc.perform(get("/.well-known/oauth-protected-resource")).andExpect(status().isOk());
    }

    @Test
    public void modifyingEndpointCannotBeAccessedUnauthenticated() throws Exception {
        mockMvc.perform(post("/api/v1/products/1/deactivate")).andExpect(status().isUnauthorized());
    }

    @Test
    public void onlyAdminCanAccessActuatorEndpoint() throws Exception {
        mockMvc.perform(get("/actuator/health").servletPath("/actuator/health").with(adminUser)).andExpect(status().isOk()).andExpect(content().string("Success"));
        mockMvc.perform(get("/actuator/health").servletPath("/actuator/health").with(managerUser)).andExpect(status().isForbidden());
        mockMvc.perform(get("/actuator/health").servletPath("/actuator/health").with(viewerUser)).andExpect(status().isForbidden());
        mockMvc.perform(get("/actuator/health")).andExpect(status().isUnauthorized());
        verifyNoInteractions(currentUserProvider);
        verifyNoInteractions(userRateLimit);
    }
}