#!/usr/bin/env bash

set -Eeuo pipefail
umask 077

readonly script_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd -P)"
readonly secret_dir="${script_dir}/secrets"

readonly -a secret_names=(
    postgres_admin_password
    inventory_app_password
    flyway_db_password
    keycloak_app_password
)

created_dir=0

cleanup() {
    local exit_status=$?
    local cleanup_failed=0
    local secret_name

    trap - EXIT

    if [[ "${exit_status}" -ne 0 && "${created_dir}" -eq 1 ]]; then
        for secret_name in "${secret_names[@]}"; do
            if ! rm -f -- "${secret_dir}/${secret_name}"; then
                cleanup_failed=1
            fi
        done

        if [[ "${cleanup_failed}" -ne 0 ]]; then
            printf '%s\n' \
                "WARNING: Unable to remove all partially generated secrets." >&2
        fi

        if ! rmdir -- "${secret_dir}" 2>/dev/null; then
            printf '%s\n' \
                "WARNING: Secrets directory could not be removed; inspect it locally." >&2
        fi
    fi

    exit "${exit_status}"
}

trap cleanup EXIT

if ! command -v openssl >/dev/null 2>&1; then
    printf '%s\n' "OpenSSL is required but was not found." >&2
    exit 1
fi

if [[ -e "${secret_dir}" || -L "${secret_dir}" ]]; then
    printf '%s\n' "Secrets directory already exists; refusing to overwrite." >&2
    exit 1
fi

mkdir -m 0700 "${secret_dir}"
created_dir=1

for secret_name in "${secret_names[@]}"; do
    secret_file="${secret_dir}/${secret_name}"

    if ! openssl rand -hex 32 > "${secret_file}"; then
        printf 'Failed to generate secret: %s\n' "${secret_name}" >&2
        exit 1
    fi

    chmod 0600 "${secret_file}"
done

created_dir=0

printf '%s\n' "Four local secret files were created successfully."
