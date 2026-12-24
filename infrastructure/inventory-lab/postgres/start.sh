#!/usr/bin/env bash
set -Eeuo pipefail

if [[ "$(id -u)" -ne 0 ]]; then
    printf '%s\n' "PostgreSQL startup wrapper must run as root." >&2
    exit 1
fi

readonly pgdata="${PGDATA:?PGDATA must be set}"
readonly source_dir="/run/secrets"
readonly target_dir="/run/postgres-bootstrap-secrets"
readonly bootstrap_marker="/var/lib/postgresql/.inventory-bootstrap-pending"

# Copy bootstrap secrets only when initializing a new database.
if [[ -e "${bootstrap_marker}" ]]; then
    printf '%s\n' "Previous PostgreSQL initialization did not complete; refusing to start." >&2
    exit 1
fi
if [[ ! -s "${pgdata}/PG_VERSION" ]]; then

    # Refuse to copy credentials to persistent storage.
    if ! awk -v target="${target_dir}" \
        '$2 == target && $3 == "tmpfs" { found=1 }
         END { exit !found }' /proc/mounts; then
        printf '%s\n' "Bootstrap secret directory must be mounted as tmpfs." >&2
        exit 1
    fi

    for secret_name in inventory_app_password flyway_db_password keycloak_app_password; do
        source_file="${source_dir}/${secret_name}"

        if [[ ! -r "${source_file}" || ! -s "${source_file}" ]]; then
            printf 'Required secret is unavailable: %s\n' "${source_file}" >&2
            exit 1
        fi
    done

    install -d -o postgres -g postgres -m 0700 "${target_dir}"

    for secret_name in inventory_app_password flyway_db_password keycloak_app_password; do
        install -o postgres -g postgres -m 0600 \
            "${source_dir}/${secret_name}" \
            "${target_dir}/${secret_name}"
    done

install -o postgres -g postgres -m 0600 \
    /dev/null "${bootstrap_marker}"
fi

exec /usr/local/bin/docker-entrypoint.sh "$@"
