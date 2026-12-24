#!/usr/bin/env bash

set +x
set -Eeuo pipefail

readonly secret_dir="/run/postgres-bootstrap-secrets"

cleanup() {
    local exit_status=$?
    trap - EXIT

    unset -v inventory_app_password \
        flyway_db_password \
        keycloak_app_password || true

    if ! rm -f -- \
        "${secret_dir}/inventory_app_password" \
        "${secret_dir}/flyway_db_password" \
        "${secret_dir}/keycloak_app_password"; then

        printf '%s\n' "Unable to remove temporary bootstrap secrets." >&2

        if [[ "${exit_status}" -eq 0 ]]; then
            exit_status=1
        fi
    fi

    exit "${exit_status}"
}

trap cleanup EXIT

read_secret() {
    local secret_name="$1"
    local secret_file="${secret_dir}/${secret_name}"
    local value

    if [[ ! -r "${secret_file}" || ! -s "${secret_file}" ]]; then
        printf 'Required secret is unavailable: %s\n' "${secret_name}" >&2
        return 1
    fi

    value="$(< "${secret_file}")"

    if [[ -z "${value}" ]]; then
        printf 'Required secret is empty: %s\n' "${secret_name}" >&2
        return 1
    fi

    if [[ "${value}" == *$'\n'* || "${value}" == *$'\r'* ]]; then
        printf 'Invalid multiline secret: %s\n' "${secret_name}" >&2
        return 1
    fi

    printf '%s' "${value}"
}

inventory_app_password="$(read_secret inventory_app_password)"
flyway_db_password="$(read_secret flyway_db_password)"
keycloak_app_password="$(read_secret keycloak_app_password)"

{
    printf '%s\n' \
        'CREATE ROLE inventory_app LOGIN;' \
        'CREATE ROLE flyway_db LOGIN;' \
        'CREATE ROLE keycloak_app LOGIN;' \
        "SET password_encryption = 'scram-sha-256';"

    printf '%s\n' '\password inventory_app'
    printf '%s\n' "$inventory_app_password" "$inventory_app_password"

    printf '%s\n' '\password flyway_db'
    printf '%s\n' "$flyway_db_password" "$flyway_db_password"

    printf '%s\n' '\password keycloak_app'
    printf '%s\n' "$keycloak_app_password" "$keycloak_app_password"

    printf '%s\n' \
        'CREATE DATABASE inventory_db OWNER postgres;' \
        'REVOKE ALL PRIVILEGES ON DATABASE inventory_db FROM PUBLIC;' \
        'GRANT CONNECT ON DATABASE inventory_db TO flyway_db, inventory_app;' \
        '\connect inventory_db' \
        'CREATE SCHEMA inventory AUTHORIZATION flyway_db;' \
        'GRANT USAGE ON SCHEMA inventory TO inventory_app;' \
        'CREATE EXTENSION pg_trgm WITH SCHEMA inventory;' \
        '\connect postgres' \
        'CREATE DATABASE keycloak_db OWNER postgres;' \
        'REVOKE ALL PRIVILEGES ON DATABASE keycloak_db FROM PUBLIC;' \
        'GRANT CONNECT ON DATABASE keycloak_db TO keycloak_app;' \
        '\connect keycloak_db' \
        'CREATE SCHEMA keycloak AUTHORIZATION keycloak_app;'

} | psql --no-psqlrc \
    --no-password \
    --set=ON_ERROR_STOP=1 \
    --username "${POSTGRES_USER}" \
    --dbname "${POSTGRES_DB}"
