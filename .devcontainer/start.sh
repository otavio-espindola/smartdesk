#!/usr/bin/env bash
set -euo pipefail

cd /workspaces/smartdesk

ensure_docker() {
  if docker info >/dev/null 2>&1; then
    return 0
  fi

  # No Codespaces o daemon do Docker pode não subir sozinho após um restart.
  if [ -x /usr/local/share/docker-init.sh ]; then
    echo "Iniciando daemon do Docker..."
    sudo /usr/local/share/docker-init.sh >/tmp/docker-init.log 2>&1 || true
  fi

  for attempt in $(seq 1 30); do
    if docker info >/dev/null 2>&1; then
      return 0
    fi
    echo "Aguardando Docker (${attempt}/30)..."
    sleep 2
  done
  return 1
}

if ! ensure_docker; then
  echo "Docker indisponível; a aplicação não foi iniciada." >&2
  exit 1
fi

docker compose up -d

for attempt in $(seq 1 60); do
  spa=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:5173/ || true)
  api=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:8080/actuator/health || true)
  if [ "$spa" = "200" ] && [ "$api" = "200" ]; then
    echo "SmartDesk pronta: SPA=$spa API=$api"
    exit 0
  fi
  sleep 3
done

echo "Timeout ao iniciar SmartDesk; confira: docker compose ps" >&2
exit 1
