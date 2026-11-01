#!/usr/bin/env bash
# Runs the CLI application. Usage: ./run.sh [args...]
# Requires CONDUCTOR_AUTH_KEY and CONDUCTOR_AUTH_SECRET (optionally CONDUCTOR_BASE_URL) in the environment.
set -euo pipefail
cd "$(dirname "$0")"

: "${CONDUCTOR_AUTH_KEY:?CONDUCTOR_AUTH_KEY is not set}"
: "${CONDUCTOR_AUTH_SECRET:?CONDUCTOR_AUTH_SECRET is not set}"

args=""
for a in "$@"; do
    args="${args:+$args,}$a"
done

exec mvn -q spring-boot:run -Ddocker.skip=true \
    -Dspring-boot.run.jvmArguments="-Dspring.devtools.restart.enabled=false" \
    ${args:+-Dspring-boot.run.arguments="$args"}
