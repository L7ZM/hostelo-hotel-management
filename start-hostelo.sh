#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
umask 077

if [[ ! -f main.jar ]]; then
    curl -fsSL --retry 3 'https://github.com/L7ZM/hostelo-portfolio-demo/releases/download/demo-v1/main.jar' -o main.jar.download
    printf '%s  %s\n' '3f88cd667c1f4eb2bef7970003bc51dd35bea03534932e56d7f0c8cc999f75e3' main.jar.download | sha256sum -c -
    mv main.jar.download main.jar
fi

set -a
source ./.env
set +a
export SPRING_PROFILES_ACTIVE=demo-hosting
export PORT="${SERVER_PORT:?Missing allocated server port}"
if [[ -n "${NEON_DATABASE_URL:-}" ]]; then
    connection=${NEON_DATABASE_URL#postgresql://}
    credentials=${connection%%@*}
    endpoint=${connection#*@}
    export DB_URL="jdbc:postgresql://${endpoint%%\?*}?sslmode=verify-full&sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory&user=${credentials%%:*}&password=${credentials#*:}"
    export DB_USERNAME= DB_PASSWORD=
    unset NEON_DATABASE_URL
fi
exec java -Xms32m -Xmx144m -Xss512k -XX:+UseSerialGC -XX:ActiveProcessorCount=2 -XX:TieredStopAtLevel=1 -jar main.jar
