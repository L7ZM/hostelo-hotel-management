#!/bin/sh
set -eu

# Neon supplies an encoded PostgreSQL URI. pgJDBC can decode its query parameters.
if [ -n "${NEON_DATABASE_URL:-}" ]; then
    connection=${NEON_DATABASE_URL#postgresql://}
    credentials=${connection%%@*}
    endpoint=${connection#*@}
    case "$credentials" in
        *:*) ;;
        *) echo "NEON_DATABASE_URL must contain a PostgreSQL role and password" >&2; exit 1 ;;
    esac
    export DB_URL="jdbc:postgresql://${endpoint%%\?*}?sslmode=verify-full&user=${credentials%%:*}&password=${credentials#*:}"
    export DB_USERNAME=
    export DB_PASSWORD=
    unset NEON_DATABASE_URL
fi

exec java -jar /app/hostelo.jar
