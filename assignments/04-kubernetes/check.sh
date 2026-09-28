#!/usr/bin/env bash
# Базовая самопроверка манифестов ДЗ 4 (локальный Kind).
set -euo pipefail

fail() { printf 'ОШИБКА: %s\n' "$1" >&2; exit 1; }
ok()   { printf 'OK   %s\n' "$1"; }

MANIFEST_DIR="${MANIFEST_DIR:-k8s}"
[ -d "$MANIFEST_DIR" ] || fail "не найден каталог $MANIFEST_DIR"
homework="$(dirname "$0")/homework.md"
[ -f "$homework" ] || fail "отсутствует обязательный файл: $homework"
command -v kubectl >/dev/null 2>&1 || fail 'команда kubectl недоступна'

# Kind cluster config тоже является YAML, но не является Kubernetes-манифестом.
manifest_files=()
while IFS= read -r f; do
  if grep -Eq '^[[:space:]]*apiVersion:[[:space:]]*kind\.x-k8s\.io/' "$f"; then
    continue
  fi
  manifest_files+=("$f")
done < <(find "$MANIFEST_DIR" -type f \( -name '*.yml' -o -name '*.yaml' \) -print)

[ "${#manifest_files[@]}" -gt 0 ] || fail 'не найдены Kubernetes YAML-манифесты'

for f in "${manifest_files[@]}"; do
  kubectl apply --dry-run=client -f "$f" >/dev/null \
    || fail "манифест не проходит client-side dry-run: $f"
done
ok "манифесты проходят client-side dry-run: $MANIFEST_DIR"

grep -Eq 'kind:[[:space:]]*Deployment' "${manifest_files[@]}" || fail 'не найден Deployment'
grep -Eq 'kind:[[:space:]]*Service' "${manifest_files[@]}" || fail 'не найден Service'
grep -Eq 'kind:[[:space:]]*Ingress' "${manifest_files[@]}" || fail 'не найден Ingress'
grep -Eq 'kind:[[:space:]]*ConfigMap' "${manifest_files[@]}" || fail 'не найден ConfigMap'
grep -Eq 'kind:[[:space:]]*Secret' "${manifest_files[@]}" || fail 'не найден Secret'
grep -Eq 'kind:[[:space:]]*StatefulSet' "${manifest_files[@]}" || fail 'не найден StatefulSet для PostgreSQL'
grep -Eq 'volumeClaimTemplates:' "${manifest_files[@]}" || fail 'не найдено постоянное хранилище StatefulSet (volumeClaimTemplates)'
grep -Eq 'imagePullSecrets:' "${manifest_files[@]}" || fail 'не найден imagePullSecrets'
grep -Eq 'readinessProbe:' "${manifest_files[@]}" || fail 'не найдена readinessProbe'
grep -Eq 'livenessProbe:' "${manifest_files[@]}" || fail 'не найдена livenessProbe'
grep -Eq 'requests:' "${manifest_files[@]}" || fail 'не найдены requests'
grep -Eq 'limits:' "${manifest_files[@]}" || fail 'не найдены limits'
ok 'обязательные типы объектов, доставка образа, probes и resources найдены'

if grep -Eq 'image:[[:space:]]*[^[:space:]]*:latest([[:space:]]|$)' "${manifest_files[@]}"; then
  fail 'в манифестах используется latest'
fi
ok 'latest в манифестах не используется'

if grep -Eq 'kind:[[:space:]]*Secret' "${manifest_files[@]}"; then
  printf 'WARN: убедитесь, что в Secret нет реальных значений\n' >&2
fi

printf '\nБазовая проверка манифестов ДЗ 4 завершена.\n'
printf 'Живой rollout, self-healing, rollback, доставку образа и сохранность данных PostgreSQL проверьте в локальном Kind.\n'
