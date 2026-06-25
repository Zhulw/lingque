#!/usr/bin/env bash
set -e

echo "========================================"
echo " Lingque GEO Deploy"
echo "========================================"

cd /opt/lingque

echo ""
echo "==> Step 1: Check git status"
git status --short

echo ""
echo "==> Step 2: Pull latest code"
git pull

echo ""
echo "==> Step 3: Build and restart backend container"
docker-compose up -d --build

echo ""
echo "==> Step 4: Show containers"
docker ps

echo ""
echo "==> Step 5: Test local backend health"
curl -f http://127.0.0.1:4000/api/v1/health

echo ""
echo ""
echo "==> Step 6: Test public backend health"
curl -f http://www.lingquegeo.com/api/v1/health

echo ""
echo ""
echo "========================================"
echo " Deploy completed successfully"
echo "========================================"