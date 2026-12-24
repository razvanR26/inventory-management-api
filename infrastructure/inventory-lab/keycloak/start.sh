#!/usr/bin/env bash

set +x
set -Eeuo pipefail

readonly secret_file="/run/secrets/keycloak_app_password"

if [[ ! -r "${secret_file}" || ! -s "${secret_file}" ]]; then
    printf '%s\n' "Required Keycloak database secret is unavailable." >&2
    exit 1
fi

db_password="$(< "${secret_file}")"

if [[ -z "${db_password}" ||
      "${db_password}" == *$'\n'* ||
      "${db_password}" == *$'\r'* ]]; then
    printf '%s\n' "Invalid Keycloak database secret format." >&2
    exit 1
fi

export KCRAW_DB_PASSWORD="${db_password}"

unset db_password

exec /opt/keycloak/bin/kc.sh start "$@"
