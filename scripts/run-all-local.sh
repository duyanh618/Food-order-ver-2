#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
LOG_DIR="$ROOT_DIR/.logs"
mkdir -p "$LOG_DIR"

export JWT_SECRET="ChangeThisToAStrongSecretKeyAtLeast32CharactersLong!"
export JWT_ISSUER="https://food-ordering-platform.local"

echo "==> [1/3] Khởi động PostgreSQL (pgvector) bằng Docker..."
docker compose -f "$ROOT_DIR/infrastructure/docker-compose.yml" up -d postgres

echo "    Đợi PostgreSQL sẵn sàng..."
for i in $(seq 1 30); do
  if docker exec food-platform-postgres pg_isready -U postgres >/dev/null 2>&1; then
    echo "    PostgreSQL đã sẵn sàng!"
    break
  fi
  sleep 1
done

start_quarkus() {
  local name="$1"
  local port="$2"
  local dir="$ROOT_DIR/backend/$name"
  echo "==> Khởi động $name tại cổng $port..."
  (
    cd "$dir"
    nohup mvn quarkus:dev -Dquarkus.http.port="$port" -Ddebug=false > "$LOG_DIR/$name.log" 2>&1 &
    echo $! > "$LOG_DIR/$name.pid"
  )
}

echo "==> [2/3] Khởi động 5 Backend Microservices..."
start_quarkus "user-service" 8081
start_quarkus "product-service" 8082
start_quarkus "order-service" 8083
start_quarkus "ai-chatbot-service" 8084
start_quarkus "api-gateway" 8080

echo "    Đợi API Gateway (http://localhost:8080/api/gateway/health) phản hồi UP..."
for i in $(seq 1 60); do
  STATUS=$(curl -s http://localhost:8080/api/gateway/health | python3 -c "import sys,json; print(json.load(sys.stdin).get('status',''))" 2>/dev/null || true)
  if [ "$STATUS" = "UP" ]; then
    echo "    Tất cả 5 Backend Microservices đã UP!"
    break
  fi
  sleep 2
done

echo "==> [3/3] Cài đặt & khởi động 2 ứng dụng Frontend (3000 & 5173)..."
(
  cd "$ROOT_DIR/frontend/customer-web"
  npm install --silent
  nohup npm run dev -- --port 3000 --host > "$LOG_DIR/customer-web.log" 2>&1 &
  echo $! > "$LOG_DIR/customer-web.pid"
)
(
  cd "$ROOT_DIR/frontend/admin-dashboard"
  npm install --silent
  nohup npm run dev -- --port 5173 --host > "$LOG_DIR/admin-dashboard.log" 2>&1 &
  echo $! > "$LOG_DIR/admin-dashboard.pid"
)

echo ""
echo "=========================================================="
echo " HỆ THỐNG ĐÃ KHỞI ĐỘNG HOÀN TẤT!"
echo " - Customer Web:    http://localhost:3000"
echo " - Admin Dashboard: http://localhost:5173"
echo " - API Gateway:     http://localhost:8080/api/gateway/health"
echo " - Logs thư mục:    $LOG_DIR"
echo "=========================================================="
