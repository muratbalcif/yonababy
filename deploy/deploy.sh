#!/usr/bin/env bash
set -euo pipefail

APP_DIR="/opt/yonababy/app"
COMPOSE="docker compose --env-file .env.production -f docker-compose.production.yml"

cd "$APP_DIR"

echo "========================================"
echo " Yonababy Production Deploy"
echo "========================================"

echo "==> Current commit"
git rev-parse --short HEAD

echo "==> Git fetch"
git fetch origin main

echo "==> Deploy commit"
git rev-parse --short origin/main

for path in Dockerfile.api Dockerfile.admin docker-compose.production.yml deploy/deploy.sh; do
    if [ -e "$path" ] && ! git ls-files --error-unmatch "$path" >/dev/null 2>&1; then
        if git cat-file -e "origin/main:$path" 2>/dev/null; then
            rm -f "$path"
        fi
    fi
done

echo "==> Git reset"
git reset --hard origin/main

echo "==> Build API"
$COMPOSE build api

echo "==> Build Admin"
$COMPOSE build admin

echo "==> Build Web"
$COMPOSE build web

echo "==> Database migrations"
$COMPOSE run --rm api \
  sh -c 'cd /app/apps/api && ./node_modules/.bin/prisma migrate deploy'

echo "==> Restart API/Admin"
$COMPOSE up -d api admin

echo "==> API health"

for i in {1..30}; do
    if curl -fsS --max-time 5 \
        http://127.0.0.1:3200/api/v1/health >/dev/null 2>&1; then

        echo "API is healthy"
        break
    fi

    if [ "$i" -eq 30 ]; then
        echo "ERROR: API health check failed"
        echo
        echo "==> API logs"
        docker logs --tail 100 yonababy-api
        exit 1
    fi

    echo "Waiting for API... ($i/30)"
    sleep 2
done

echo "==> Admin health"

for i in {1..60}; do
    if curl -fsS --max-time 5 \
        http://127.0.0.1:3201/ >/dev/null 2>&1; then

        echo "Admin is healthy"
        break
    fi

    if [ "$i" -eq 60 ]; then
        echo "ERROR: Admin health check failed"
        echo
        echo "==> Admin logs"
        docker logs --tail 150 yonababy-admin
        exit 1
    fi

    echo "Waiting for Admin... ($i/60)"
    sleep 2
done

echo "==> Restart Web"
if docker ps -a --format '{{.Names}}' | grep -qx 'yonababy-web-web-1'; then
    echo "==> Remove previous standalone web container"
    docker rm -f yonababy-web-web-1
fi
$COMPOSE up -d web

echo "==> Web health"

for i in {1..30}; do
    code="$(curl -sS -o /dev/null -w '%{http_code}' --max-time 5 http://127.0.0.1:3302/ || true)"
    case "$code" in
        2*)
            echo "Web is healthy ($code)"
            break
            ;;
    esac

    if [ "$i" -eq 30 ]; then
        echo "ERROR: Web health check failed (HTTP ${code:-none})"
        echo
        echo "==> Web logs"
        docker logs --tail 100 yonababy-web
        exit 1
    fi

    echo "Waiting for Web... ($i/30) HTTP ${code:-none}"
    sleep 2
done

echo
echo "========================================"
echo " Deployment completed successfully"
echo " Commit: $(git rev-parse HEAD)"
echo "========================================"
