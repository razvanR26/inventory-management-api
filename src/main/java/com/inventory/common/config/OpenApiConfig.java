package com.inventory.common.config;

import com.inventory.common.exception.ApiErrorResponse;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.utils.SpringDocAnnotationsUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPIConfig() {
        Info projectInfo = new Info();
        projectInfo.setTitle("Inventory Management REST API");
        projectInfo.setVersion("1.0.0");
        projectInfo.setDescription("""
                Inventory Management REST API is a backend application designed to manage a single warehouse and its inventory operations.
                The API provides functionality for managing products, categories, suppliers, and product-supplier relationships. It supports inventory tracking and stock movements, including stock entries, withdrawals, and adjustments, as well as inventory reporting and idempotent request processing.
                The application emphasizes data integrity and consistency through immutable stock movement records, optimistic locking for concurrent inventory updates, transactional data operations, and centralized request validation and error handling.
                Security is implemented through Keycloak-based JWT authentication and role-based access control using Spring Security. The API also incorporates per-user rate limiting to help protect its endpoints from excessive requests.
                PostgreSQL is used for data persistence, with Flyway managing database schema migrations.""");
        SecurityScheme securityScheme = new SecurityScheme();
        securityScheme.setType(SecurityScheme.Type.HTTP);
        securityScheme.setScheme("bearer");
        securityScheme.setBearerFormat("JWT");
        Components components = new Components();
        components.addSecuritySchemes("bearerAuth", securityScheme);
        SecurityRequirement securityRequirement = new SecurityRequirement();
        securityRequirement.addList("bearerAuth");
        return new OpenAPI().info(projectInfo).components(components).security(List.of(securityRequirement));
    }

    @Bean
    public OpenApiCustomizer apiErrorResponsesCustomizer() {
        return openApi -> {
            Schema<?> errorSchema = SpringDocAnnotationsUtils.extractSchema(
                    openApi.getComponents(),
                    ApiErrorResponse.class,
                    null,
                    null,
                    openApi.getSpecVersion()
            );
            ApiResponse badRequest = createApiResponse(errorSchema, "The request is invalid or fails validation");
            openApi.getComponents().addResponses("BadRequest", badRequest);
            ApiResponse notFound = createApiResponse(errorSchema, "The requested resource was not found");
            openApi.getComponents().addResponses("NotFound", notFound);
            ApiResponse conflict = createApiResponse(errorSchema, "The request could not be completed due to a conflict with the current state of the resource");
            openApi.getComponents().addResponses("Conflict", conflict);
            ApiResponse unprocessableContent = createApiResponse(errorSchema, "The request cannot be processed because the idempotency key was previously used with a different request");
            openApi.getComponents().addResponses("UnprocessableContent", unprocessableContent);
            ApiResponse internalServerError = createApiResponse(errorSchema, "An unexpected internal server error occurred while processing the request");
            openApi.getComponents().addResponses("InternalServerError", internalServerError);
            ApiResponse unauthorized = createApiResponseForSpringSecurity("Authentication is required or the bearer token is invalid");
            openApi.getComponents().addResponses("Unauthorized", unauthorized);
            ApiResponse forbidden = createApiResponseForSpringSecurity("The authenticated user does not have the required role to access this resource");
            openApi.getComponents().addResponses("Forbidden", forbidden);
            ApiResponse tooManyRequests = new ApiResponse();
            tooManyRequests.setDescription("The authenticated user has exceeded the allowed request rate");
            openApi.getComponents().addResponses("TooManyRequests", tooManyRequests);
        };
    }

    private ApiResponse createApiResponse(Schema<?> errorSchema, String description) {
        MediaType mediaType = new MediaType();
        mediaType.setSchema(errorSchema);
        Content content = new Content();
        content.addMediaType("application/json", mediaType);
        ApiResponse apiResponse = new ApiResponse();
        apiResponse.setDescription(description);
        apiResponse.setContent(content);
        return apiResponse;
    }

    private ApiResponse createApiResponseForSpringSecurity(String message) {
        ApiResponse apiResponse = new ApiResponse();
        apiResponse.setDescription(message);
        Header header = new Header().description("Bearer authentication challenge").schema(new StringSchema());
        apiResponse.addHeaderObject("WWW-Authenticate", header);
        return apiResponse;
    }
}