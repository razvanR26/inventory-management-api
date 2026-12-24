package com.inventory.security.ratelimit;

import com.inventory.security.identity.CurrentUserProvider;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserRateLimitFilterTest {

    @Mock
    private CurrentUserProvider currentUserProvider;

    @Mock
    private UserRateLimit userRateLimit;

    @InjectMocks
    private UserRateLimitFilter userRateLimitFilter;

    @Test
    public void filterSkipsNonApiRequests() throws Exception{
        MockHttpServletRequest mockHttpServletRequest = new MockHttpServletRequest();
        mockHttpServletRequest.setServletPath("/actuator/health");
        MockHttpServletResponse mockHttpServletResponse = new MockHttpServletResponse();
        FilterChain filterChain = mock(FilterChain.class);
        userRateLimitFilter.doFilter(mockHttpServletRequest, mockHttpServletResponse, filterChain);
        verify(filterChain, times(1)).doFilter(mockHttpServletRequest, mockHttpServletResponse);
        verifyNoInteractions(currentUserProvider, userRateLimit);
    }

    @Test
    public void filterAllowsApiRequestWhenTokenAvailable() throws Exception {
        MockHttpServletRequest mockHttpServletRequest = new MockHttpServletRequest();
        mockHttpServletRequest.setServletPath("/api/v1/products");
        MockHttpServletResponse mockHttpServletResponse = new MockHttpServletResponse();
        FilterChain filterChain = mock(FilterChain.class);
        when(currentUserProvider.getCurrentUserSubject()).thenReturn("test");
        when(userRateLimit.tryConsumeToken("test")).thenReturn(true);
        userRateLimitFilter.doFilter(mockHttpServletRequest, mockHttpServletResponse, filterChain);
        verify(filterChain, times(1)).doFilter(mockHttpServletRequest, mockHttpServletResponse);
        verify(currentUserProvider, times(1)).getCurrentUserSubject();
        verify(userRateLimit, times(1)).tryConsumeToken("test");
    }

    @Test
    public void filterRejectsApiRequestWhenTokenUnavailable() throws Exception {
        MockHttpServletRequest mockHttpServletRequest = new MockHttpServletRequest();
        mockHttpServletRequest.setServletPath("/api/v1/products");
        MockHttpServletResponse mockHttpServletResponse = new MockHttpServletResponse();
        FilterChain filterChain = mock(FilterChain.class);
        when(currentUserProvider.getCurrentUserSubject()).thenReturn("test");
        when(userRateLimit.tryConsumeToken("test")).thenReturn(false);
        userRateLimitFilter.doFilter(mockHttpServletRequest, mockHttpServletResponse, filterChain);
        assertEquals(HttpStatus.TOO_MANY_REQUESTS.value(), mockHttpServletResponse.getStatus());
        verify(filterChain, never()).doFilter(mockHttpServletRequest, mockHttpServletResponse);
        verify(currentUserProvider, times(1)).getCurrentUserSubject();
        verify(userRateLimit, times(1)).tryConsumeToken("test");
    }
}