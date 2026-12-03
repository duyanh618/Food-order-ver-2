#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
LOG_DIR="$ROOT_DIR/.logs"

if [ -d "$LOG_DIR" ]; then
  for pidfile in "$LOG_DIR"/*.pid; do
    [ -e "$pidfile" ] || continue
    PID=$(cat "$pidfile")
    if kill -0 "$PID" 2>/dev/null; then
      echo "Dừng tiến trình $(basename "$pidfile" .pid) (PID $PID)..."
      kill "$PID" 2>/dev/null || true
    fi
    rm -f "$pidfile"
  done
fi

docker compose -f "$ROOT_DIR/infrastructure/docker-compose.yml" stop postgres
echo "Đã dừng toàn bộ dịch vụ local."
