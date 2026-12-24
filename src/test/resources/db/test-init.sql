CREATE ROLE flyway_db WITH LOGIN;

CREATE ROLE inventory_app WITH LOGIN;

CREATE SCHEMA inventory AUTHORIZATION flyway_db;

CREATE EXTENSION pg_trgm WITH SCHEMA inventory;

GRANT USAGE ON SCHEMA inventory TO inventory_app;