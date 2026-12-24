package com.inventory.security.jwt;

import com.inventory.common.jackson.PatchFieldDeserializerProvider;
import com.inventory.security.config.ActuatorControllerTest;
import com.inventory.security.config.SecurityConfig;
import com.inventory.security.identity.CurrentUserProvider;
import com.inventory.security.ratelimit.UserRateLimit;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ActuatorControllerTest.class)
@Import({SecurityConfig.class, PatchFieldDeserializerProvider.class})
@ActiveProfiles("test")
public class JwtResourceServerIntegrationTest {

    private static final KeyPair rsaKeyPair;

    private static final KeyPair differentRsaKeyPair;

    private static final String keyId = "inventory-test-key";

    private static final HttpServer httpServer;

    private static final ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    private CurrentUserProvider currentUserProvider;

    @MockitoBean
    private UserRateLimit userRateLimit;

    @Autowired
    private MockMvc mockMvc;

    @Test
    public void jwtIntegrationSuccess() throws Exception {
        mockMvc.perform(get("/actuator/health").header(HttpHeaders.AUTHORIZATION, "Bearer " + generateJwt("inventory-api", rsaKeyPair.getPrivate(), Instant.now())))
                .andExpect(status().isOk())
                .andExpect(content().string("Success"));
    }

    @Test
    public void jwtIntegrationInvalidAud() throws Exception {
        mockMvc.perform(get("/actuator/health").header(HttpHeaders.AUTHORIZATION, "Bearer " + generateJwt("another-api", rsaKeyPair.getPrivate(), Instant.now())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void jwtWithInvalidSignatureIsRejected() throws Exception {
        mockMvc.perform(get("/actuator/health").header(HttpHeaders.AUTHORIZATION, "Bearer " + generateJwt("inventory-api", differentRsaKeyPair.getPrivate(), Instant.now())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void jwtWithExpiredTokenIsRejected() throws Exception {
        mockMvc.perform(get("/actuator/health")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + generateJwt("inventory-api", rsaKeyPair.getPrivate(), Instant.now().minus(Duration.ofMinutes(10)))))
                .andExpect(status().isUnauthorized());
    }

    @AfterAll
    public static void stopHttpServer() {
        httpServer.stop(0);
    }

    private static KeyPair generateRsaKeyPair() throws GeneralSecurityException {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        return generator.generateKeyPair();
    }

    static {
        try {
            rsaKeyPair = generateRsaKeyPair();
            differentRsaKeyPair = generateRsaKeyPair();
            httpServer = startOidcTestServer();
        } catch (GeneralSecurityException | IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private static String jwksDocGenerator() {
        RSAKey rsaKey = new RSAKey.Builder(
                (RSAPublicKey) rsaKeyPair.getPublic())
                .keyUse(KeyUse.SIGNATURE)
                .algorithm(JWSAlgorithm.RS256)
                .keyID(keyId)
                .build();
        JWKSet jwkSet = new JWKSet(rsaKey);
        return jwkSet.toString();
    }

    private static HttpServer startOidcTestServer() throws IOException {
        HttpServer httpServer = HttpServer.create();
        InetSocketAddress inetSocketAddress = new InetSocketAddress("127.0.0.1", 0);
        httpServer.bind(inetSocketAddress, 0);
        int port = httpServer.getAddress().getPort();
        String issuerUri = "http://127.0.0.1:" + port;
        String jwksUri = issuerUri + "/jwks";
        httpServer.createContext("/jwks", exchange -> {
            try(exchange) {
                if(!exchange.getRequestMethod().equals("GET")) {
                    exchange.getResponseHeaders().set("Allow", "GET");
                    exchange.sendResponseHeaders(405, -1);
                    return;
                }
                byte[] jwksDocBytes = jwksDocGenerator().getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
                exchange.sendResponseHeaders(200, jwksDocBytes.length);
                exchange.getResponseBody().write(jwksDocBytes);
            }
        });
        httpServer.createContext("/.well-known/openid-configuration", exchange -> {
            try(exchange) {
                if(!exchange.getRequestMethod().equals("GET")) {
                    exchange.getResponseHeaders().set("Allow", "GET");
                    exchange.sendResponseHeaders(405, -1);
                    return;
                }
                byte[] oidcMetadataDocBytes = oidcMetadataGenerator(issuerUri, jwksUri).getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
                exchange.sendResponseHeaders(200, oidcMetadataDocBytes.length);
                exchange.getResponseBody().write(oidcMetadataDocBytes);
            }
        });
        httpServer.start();
        return httpServer;
    }

    private static String oidcMetadataGenerator(String issuerUri, String jwksUri) {
        Map<String, String> oidcMetadata = new HashMap<>();
        oidcMetadata.put("issuer", issuerUri);
        oidcMetadata.put("jwks_uri", jwksUri);
        return objectMapper.writeValueAsString(oidcMetadata);
    }

    private static String issuerUriCreation() {
        return "http://127.0.0.1:" + httpServer.getAddress().getPort();
    }

    @DynamicPropertySource
    private static void resourcesConfig(DynamicPropertyRegistry registry) {
        registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri", JwtResourceServerIntegrationTest::issuerUriCreation);
    }

    private static String generateJwt(String audience, PrivateKey privateKey, Instant issuedTime) throws JOSEException {
        Map<String, List<String>> apiRolesMap = Map.of("roles", List.of("ADMIN"));
        Map<String, Map<String, List<String>>> resourceAccess = new HashMap<>();
        resourceAccess.put("inventory-api", apiRolesMap);
        JWSHeader jwsHeader = new JWSHeader.Builder(JWSAlgorithm.RS256)
                .type(JOSEObjectType.JWT)
                .keyID(keyId)
                .build();
        JWTClaimsSet jwtClaimsSet = new JWTClaimsSet.Builder()
                .issuer(issuerUriCreation())
                .subject("test-user")
                .audience(audience)
                .issueTime(Date.from(issuedTime))
                .expirationTime(Date.from(issuedTime.plus(Duration.ofMinutes(5))))
                .claim("resource_access", resourceAccess)
                .build();
        RSASSASigner rsassaSigner = new RSASSASigner(privateKey);
        SignedJWT signedJWT = new SignedJWT(jwsHeader, jwtClaimsSet);
        signedJWT.sign(rsassaSigner);
        return signedJWT.serialize();
    }
}