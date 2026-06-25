#!/usr/bin/env bash
set -e

PROJECT_DIR="/opt/lingque"
LOCAL_HEALTH_URL="http://127.0.0.1:4000/api/v1/health"
PUBLIC_HEALTH_URL="http://www.lingquegeo.com/api/v1/health"

check_health() {
  local url="$1"
  local name="$2"
  local max_retry=30
  local i=1

  echo "==> Waiting for ${name} health check"
  while [ "$i" -le "$max_retry" ]; do
    if curl -fsS "$url" >/tmp/lingque_health_check.out 2>/dev/null; then
      cat /tmp/lingque_health_check.out
      rm -f /tmp/lingque_health_check.out
      echo ""
      return 0
    fi
    echo "${name} not ready yet (${i}/${max_retry})"
    sleep 2
    i=$((i + 1))
  done

  echo "ERROR: ${name} health check failed: ${url}"
  docker ps -a | grep lingque-backend || true
  docker logs --tail=120 lingque-backend || true
  exit 1
}

echo "========================================"
echo " Lingque GEO Deploy"
echo "========================================"

cd "$PROJECT_DIR"

echo ""
echo "==> Step 1: Check required files"
if [ ! -f .env.prod ]; then
  echo "ERROR: .env.prod not found in $PROJECT_DIR"
  echo "Please create it from .env.example and fill production values."
  exit 1
fi

echo ""
echo "==> Step 2: Check git status"
git status --short

echo ""
echo "==> Step 3: Pull latest code"
git pull

echo ""
echo "==> Step 4: Build and restart backend container"
echo "==> Clean old backend containers if exists"
docker ps -a --format '{{.ID}} {{.Names}} {{.Image}}' | awk '/lingque-backend|lingque_backend/ {print $1}' | xargs -r docker rm -f

docker-compose up -d --build --force-recreate --remove-orphans

echo ""
echo "==> Step 5: Show containers"
docker ps | grep lingque-backend || true

echo ""
echo "==> Step 6: Test local backend health"
check_health "$LOCAL_HEALTH_URL" "local backend"

echo ""
echo "==> Step 7: Test public backend health"
check_health "$PUBLIC_HEALTH_URL" "public backend"

echo ""
echo "========================================"
echo " Deploy completed successfully"
echo "========================================"
