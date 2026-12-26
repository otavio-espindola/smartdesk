#!/bin/sh
set -eu

JAVA_OPTS="${JAVA_OPTS:--XX:MaxRAMPercentage=65 -XX:+UseSerialGC}"
PORT="${PORT:-80}"

envsubst '${PORT}' < /etc/nginx/templates/default.conf.template > /etc/nginx/conf.d/default.conf

# shellcheck disable=SC2086
java $JAVA_OPTS -jar /app/app.jar &
JAVA_PID=$!

cleanup() {
  kill -TERM "$JAVA_PID" 2>/dev/null || true
}
trap cleanup TERM INT

for _ in $(seq 1 120); do
  if curl -fsS http://127.0.0.1:8080/actuator/health >/dev/null 2>&1; then
    break
  fi
  if ! kill -0 "$JAVA_PID" 2>/dev/null; then
    echo "Backend encerrou durante a inicializacao." >&2
    exit 1
  fi
  sleep 1
done

nginx -g 'daemon off;' &
NGINX_PID=$!
wait "$NGINX_PID"
cleanup
wait "$JAVA_PID" 2>/dev/null || true
