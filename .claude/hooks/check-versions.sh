#!/usr/bin/env bash
set -uo pipefail

# a second block in the same turn would loop forever when the version cannot be raised
if grep -q '"stop_hook_active": *true'; then
    exit 0
fi
cd "${CLAUDE_PROJECT_DIR:-.}" || exit 0
if ! out=$(scripts/check-versions.sh 2>&1); then
    printf '%s\n' "$out" >&2
    exit 2
fi
