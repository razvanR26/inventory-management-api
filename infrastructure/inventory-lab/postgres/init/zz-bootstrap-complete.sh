#!/usr/bin/env bash
set -Eeuo pipefail

readonly bootstrap_marker="/var/lib/postgresql/.inventory-bootstrap-pending"

if [[ ! -f "${bootstrap_marker}" ]]; then
    printf '%s\n' "Bootstrap completion marker is missing." >&2
    exit 1
fi

rm -f -- "${bootstrap_marker}"
