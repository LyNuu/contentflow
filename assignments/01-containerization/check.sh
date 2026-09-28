#!/usr/bin/env bash
# Самопроверка ДЗ 1: структура, запуск через proxy, non-root, сохранность данных.
# Запуск из корня студенческого репозитория:
#   bash assignments/01-containerization/check.sh
set -euo pipefail

PROXY_URL="${PROXY_URL:-http://localhost:8080}"
COMPOSE_FILE="${COMPOSE_FILE:-}"
TIMEOUT_S="${TIMEOUT_S:-120}"

ok()  { printf 'OK   %s\n' "$1"; }
fail(){ printf 'FAIL %s\n' "$1" >&2; exit 1; }
warn(){ printf 'WARN %s\n' "$1"; }

# 1. Необходимые файлы
if [ -z "$COMPOSE_FILE" ]; then
  for c in compose.yaml compose.yml docker-compose.yaml docker-compose.yml; do
    if [ -f "$c" ]; then COMPOSE_FILE="$c"; break; fi
  done
fi
[ -n "$COMPOSE_FILE" ] || fail "не найден Compose-файл (compose.yaml/compose.yml/...)"
for f in Dockerfile .dockerignore nginx/default.conf; do
  [ -f "$f" ] || fail "отсутствует обязательный файл: $f"
done
homework="$(dirname "$0")/homework.md"
[ -f "$homework" ] || fail "отсутствует обязательный файл: $homework"
[ ! -f .env ] || warn "найден .env - убедитесь, что он добавлен в .gitignore"
grep -qx '.env' .gitignore 2>/dev/null || warn ".env не найден в .gitignore"
ok "необходимые файлы на месте (Compose: $COMPOSE_FILE)"

# 2. Инструменты
command -v docker >/dev/null 2>&1 || fail "docker недоступен"
command -v curl   >/dev/null 2>&1 || fail "curl недоступен"

# 3. Compose-конфигурация и сервисы
docker compose -f "$COMPOSE_FILE" config >/dev/null || fail "compose-конфигурация невалидна"
services="$(docker compose -f "$COMPOSE_FILE" config --services)"
for s in proxy app db; do
  printf '%s\n' "$services" | grep -qx "$s" || fail "нет обязательного сервиса: $s"
done
ok "сервисы proxy, app, db объявлены"

# 4. Dockerfile: non-root, без latest
grep -Eq '^[[:space:]]*USER[[:space:]]+' Dockerfile || fail "в Dockerfile не задан USER"
if grep -Eqi ':[[:space:]]*latest([[:space:]]|$)' Dockerfile; then
  fail "в Dockerfile обнаружен тег latest"
fi
ok "Dockerfile: задан USER и нет latest"

# 5. Сборка и запуск
docker compose -f "$COMPOSE_FILE" down --remove-orphans
docker compose -f "$COMPOSE_FILE" up -d --build
ok "стек собран и запущен"

# 6. Readiness через proxy
ready=0
deadline=$(( $(date +%s) + TIMEOUT_S ))
while [ "$(date +%s)" -lt "$deadline" ]; do
  if curl --fail --silent "$PROXY_URL/actuator/health/readiness" >/dev/null 2>&1; then
    ready=1; break
  fi
  sleep 2
done
[ "$ready" = 1 ] || fail "readiness через proxy не достигнут за ${TIMEOUT_S}s"
curl --fail --silent "$PROXY_URL/" >/dev/null || fail "главная страница через proxy недоступна"
curl --fail --silent "$PROXY_URL/api/version" >/dev/null || fail "/api/version через proxy недоступен"
ok "приложение отвечает через proxy ($PROXY_URL): /, /api/version, readiness=UP"

# 7. Процесс не от root
uid="$(docker compose -f "$COMPOSE_FILE" exec -T app id -u 2>/dev/null || true)"
if [ -z "$uid" ] || [ "$uid" = "0" ]; then
  fail "процесс в сервисе app запущен от root (uid=${uid:-?})"
fi
ok "процесс app работает не от root (uid=$uid)"

# 8. Сохранность данных: создаём отличимую запись, удаляем контейнеры, создаём их заново.
marker="Persistence$(date +%s)"
contact="@vol$(date +%s)"
curl --fail --silent --show-error -o /dev/null \
  -X POST \
  --data-urlencode "firstName=Volume" \
  --data-urlencode "lastName=$marker" \
  --data-urlencode "alias=volume-check" \
  --data-urlencode "city=Test" \
  --data-urlencode "contact=$contact" \
  "$PROXY_URL/creators/new" || fail "не удалось создать контрольную запись для проверки volume"

if ! curl --fail --silent --show-error -L "$PROXY_URL/creators?lastName=$marker" | grep -Fq "$marker"; then
  fail "контрольная запись не найдена до пересоздания контейнеров"
fi
ok "создана контрольная запись для проверки persistence ($marker)"

docker compose -f "$COMPOSE_FILE" down
docker compose -f "$COMPOSE_FILE" up -d
ready=0
deadline=$(( $(date +%s) + TIMEOUT_S ))
while [ "$(date +%s)" -lt "$deadline" ]; do
  if curl --fail --silent "$PROXY_URL/actuator/health/readiness" >/dev/null 2>&1; then
    ready=1; break
  fi
  sleep 2
done
[ "$ready" = 1 ] || fail "readiness не восстановился после пересоздания контейнеров"

if ! curl --fail --silent --show-error -L "$PROXY_URL/creators?lastName=$marker" | grep -Fq "$marker"; then
  fail "контрольная запись исчезла после docker compose down/up - проверьте именованный volume БД"
fi
ok "после удаления и повторного создания контейнеров контрольная запись сохранилась"

printf '\nДЗ 1 прошло самопроверку: структура, запуск через proxy, non-root, сохранность данных.\n'
