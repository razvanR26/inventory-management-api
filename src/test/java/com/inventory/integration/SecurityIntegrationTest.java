package com.inventory.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class SecurityIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    public void inventoryAppHasExpectedDatabasePrivileges() {
        String currentUser = jdbcTemplate.queryForObject(
                "SELECT current_user",
                String.class);
        String schemaOwner = jdbcTemplate.queryForObject(
                "SELECT schema_owner FROM information_schema.schemata WHERE schema_name = 'inventory'",
                String.class);
        List<String> tablesOwner = jdbcTemplate.queryForList(
                "SELECT tableowner FROM pg_catalog.pg_tables WHERE schemaname = 'inventory'",
                String.class
        );
        boolean usageOnSchemaForApp = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT has_schema_privilege(current_user, 'inventory', 'USAGE')",
                Boolean.class));
        boolean createOnSchemaForApp = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT has_schema_privilege(current_user, 'inventory', 'CREATE')",
                Boolean.class));
        boolean createOnDatabaseForApp = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT has_database_privilege(current_user, current_database(), 'CREATE')",
                Boolean.class));
        boolean appHasDeleteOnIdempotencyRecords = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT has_table_privilege(current_user, 'inventory.idempotency_records', 'DELETE')",
                Boolean.class));
        List<Map<String, Object>> forbiddenPrivileges = jdbcTemplate.queryForList(
                "SELECT table_name, privilege FROM (" +
                        "    VALUES" +
                        "        ('categories', 'DELETE')," +
                        "        ('categories', 'TRUNCATE')," +
                        "        ('suppliers', 'DELETE')," +
                        "        ('suppliers', 'TRUNCATE')," +
                        "        ('products', 'DELETE')," +
                        "        ('products', 'TRUNCATE')," +
                        "        ('product_supplier', 'DELETE')," +
                        "        ('product_supplier', 'TRUNCATE')," +
                        "        ('inventory', 'DELETE')," +
                        "        ('inventory', 'TRUNCATE')," +
                        "        ('stock_movements', 'UPDATE')," +
                        "        ('stock_movements', 'DELETE')," +
                        "        ('stock_movements', 'TRUNCATE')," +
                        "        ('idempotency_records', 'TRUNCATE')" +
                        ") AS forbidden(table_name, privilege)" +
                        " WHERE has_table_privilege(" +
                        " current_user," +
                        " 'inventory.' || table_name, privilege)");
        assertEquals("inventory_app", currentUser);
        assertEquals("flyway_db", schemaOwner);
        assertFalse(tablesOwner.isEmpty());
        assertTrue(tablesOwner.stream().allMatch(e -> Objects.equals(e, "flyway_db")));
        assertTrue(usageOnSchemaForApp);
        assertFalse(createOnSchemaForApp);
        assertFalse(createOnDatabaseForApp);
        assertTrue(appHasDeleteOnIdempotencyRecords);
        assertTrue(forbiddenPrivileges.isEmpty(), () -> "Unexpected privileges found: " + forbiddenPrivileges);
    }
}