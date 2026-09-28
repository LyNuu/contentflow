#!/usr/bin/env bash
# Базовая статическая самопроверка ДЗ 2.
set -euo pipefail

fail() { printf 'ОШИБКА: %s\n' "$1" >&2; exit 1; }
ok()   { printf 'OK   %s\n' "$1"; }

SCRIPT_DIR="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
REPO_ROOT="$(CDPATH= cd -- "$SCRIPT_DIR/../.." && pwd)"
WORKFLOW_DIR="$REPO_ROOT/.gitea/workflows"
HOMEWORK="$SCRIPT_DIR/homework.md"

[ -d "$WORKFLOW_DIR" ] || fail "не найден каталог $WORKFLOW_DIR"

workflow_files=()
while IFS= read -r file; do
  workflow_files+=("$file")
done < <(find "$WORKFLOW_DIR" -type f \( -name '*.yml' -o -name '*.yaml' \) -print)

[ "${#workflow_files[@]}" -gt 0 ] || fail 'не найдены workflow-файлы'

if grep -Eq ':latest([^A-Za-z0-9._-]|$)' "${workflow_files[@]}"; then
  fail 'в workflow обнаружен тег latest'
fi
ok 'latest в workflow не используется'

[ -f "$HOMEWORK" ] || fail "отсутствует обязательный файл: $HOMEWORK"
ok 'найден homework.md'

printf '\nБазовая статическая проверка завершена.\n'
printf 'Остальные свойства ДЗ 2 проверяются по workflow и фактическим артефактам в Gitea.\n'
