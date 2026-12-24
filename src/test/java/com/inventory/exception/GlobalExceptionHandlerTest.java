package com.inventory.exception;

import com.inventory.common.exception.GlobalExceptionHandler;
import com.inventory.common.jackson.PatchFieldDeserializerProvider;
import com.inventory.security.identity.CurrentUserProvider;
import com.inventory.security.ratelimit.UserRateLimit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(GlobalExceptionHandlerTestController.class)
@Import({GlobalExceptionHandler.class, PatchFieldDeserializerProvider.class})
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
public class GlobalExceptionHandlerTest {

    @MockitoBean
    private CurrentUserProvider currentUserProvider;

    @MockitoBean
    private UserRateLimit userRateLimit;

    @Autowired
    private MockMvc mockMvc;

    @Test
    public void unexpectedExceptionReturnsInternalServerError() throws Exception {
        mockMvc.perform(get("/test/exceptions/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("An unexpected internal server error occurred"));
    }

    @Test
    public void parameterTypeMismatchReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/test/exceptions/parameter").param("param", "test"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("The request is invalid or malformed"));
    }

    @Test
    public void argumentNotValidReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/test/exceptions/body").contentType(MediaType.APPLICATION_JSON).content("{\"testValue\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors").isMap())
                .andExpect(jsonPath("$.fieldErrors.testValue").isArray())
                .andExpect(jsonPath("$.fieldErrors.testValue[0]").isNotEmpty());
    }

    @Test
    public void invalidJsonReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/test/exceptions/body").contentType(MediaType.APPLICATION_JSON).content("{\"testValue\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("The request is invalid or malformed"));
    }
}