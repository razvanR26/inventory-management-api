package com.inventory.integration;

import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HexFormat;

@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {

    private static final PostgreSQLContainer testContainer =
            new PostgreSQLContainer(DockerImageName.parse("postgres:18.7"))
                    .withInitScript("db/test-init.sql")
                    .withDatabaseName("inventory_test")
                    .withUsername("inventory_test_admin")
                    .withPassword(randomPassword());

    private static final String flywayTestPass = randomPassword();
    private static final String inventoryAppTestPass = randomPassword();

    @MockitoBean
    private JwtDecoder jwtDecoderMock;

    private static String randomPassword() {
        byte[] bytes = new byte[32];
        SecureRandom secureRandom = new SecureRandom();
        secureRandom.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    static {
        testContainer.start();
        try {
            configureUsersPasswords();
        } catch (SQLException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private static void configureUsersPasswords() throws SQLException {
        try(Connection c = DriverManager.getConnection(testContainer.getJdbcUrl(), testContainer.getUsername(), testContainer.getPassword())) {
            try(Statement statement = c.createStatement()) {
                statement.execute("ALTER ROLE flyway_db WITH PASSWORD '" + flywayTestPass + "'");
                statement.execute("ALTER ROLE inventory_app WITH PASSWORD '" + inventoryAppTestPass + "'");
            }
        }
    }

    @DynamicPropertySource
    private static void resourcesConfig(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", testContainer::getJdbcUrl);
        registry.add("spring.datasource.username", () -> "inventory_app");
        registry.add("spring.datasource.password", () -> inventoryAppTestPass);
        registry.add("spring.flyway.url", testContainer::getJdbcUrl);
        registry.add("spring.flyway.user", () -> "flyway_db");
        registry.add("spring.flyway.password", () -> flywayTestPass);
    }
}