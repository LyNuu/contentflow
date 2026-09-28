#!/usr/bin/env bash
# Базовая самопроверка ДЗ 3.
set -euo pipefail

fail() { printf 'ОШИБКА: %s\n' "$1" >&2; exit 1; }
ok()   { printf 'OK   %s\n' "$1"; }

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd -- "$SCRIPT_DIR/../.." && pwd)"

ANSIBLE_DIR="$REPO_ROOT/ansible"
INVENTORY="$ANSIBLE_DIR/inventory/hosts.yml"
DEPLOY_PLAYBOOK="$ANSIBLE_DIR/playbooks/deploy.yml"
ROLES_DIR="$ANSIBLE_DIR/roles"
HOMEWORK="$SCRIPT_DIR/homework.md"
HOST_VARS_DIR="$ANSIBLE_DIR/inventory/host_vars"
STAGE_VARS="$HOST_VARS_DIR/stage.yml"
PROD_VARS="$HOST_VARS_DIR/prod.yml"

[ -d "$ANSIBLE_DIR" ] || fail "не найден каталог $ANSIBLE_DIR"
[ -f "$ANSIBLE_DIR/ansible.cfg" ] || fail "не найден $ANSIBLE_DIR/ansible.cfg"
[ -f "$INVENTORY" ] || fail "не найден inventory: $INVENTORY"
[ -d "$ANSIBLE_DIR/playbooks" ] || fail "не найден каталог $ANSIBLE_DIR/playbooks"
[ -d "$ROLES_DIR" ] || fail "не найден каталог $ROLES_DIR"
[ -f "$DEPLOY_PLAYBOOK" ] || fail "не найден $DEPLOY_PLAYBOOK"
[ -f "$HOMEWORK" ] || fail "отсутствует обязательный файл: $HOMEWORK"
[ -f "$STAGE_VARS" ] || fail "не найден $STAGE_VARS"
[ -f "$PROD_VARS" ] || fail "не найден $PROD_VARS"

command -v ansible-playbook >/dev/null 2>&1 || fail 'команда ansible-playbook недоступна'
command -v ansible-inventory >/dev/null 2>&1 || fail 'команда ansible-inventory недоступна'
command -v docker >/dev/null 2>&1 || fail 'команда docker недоступна'

docker version >/dev/null 2>&1 || fail 'Docker Engine недоступен'
docker compose version >/dev/null 2>&1 || fail 'Docker Compose v2 недоступен'

(
  cd "$ANSIBLE_DIR"
  ansible-inventory --graph >/dev/null
) || fail 'inventory не читается Ansible с выданным ansible.cfg'
ok "inventory читается через $ANSIBLE_DIR/ansible.cfg"

inventory_list="$(cd "$ANSIBLE_DIR" && ansible-inventory --list)"
printf '%s' "$inventory_list" | grep -q '"stage"' || fail 'в inventory не найдена логическая цель stage'
printf '%s' "$inventory_list" | grep -q '"prod"'  || fail 'в inventory не найдена логическая цель prod'
ok 'inventory содержит stage и prod'

(
  cd "$ANSIBLE_DIR"
  ansible-playbook playbooks/deploy.yml --syntax-check >/dev/null
) || fail "deploy не проходит --syntax-check: $DEPLOY_PLAYBOOK"
ok "deploy проходит --syntax-check: $DEPLOY_PLAYBOOK"

find "$ROLES_DIR" -mindepth 2 -maxdepth 3 -type f \
  \( -path '*/tasks/main.yml' -o -path '*/tasks/main.yaml' \) | grep -q . \
  || fail 'в ansible/roles не найдена ни одна role с tasks/main.yml'
ok 'в roles найдена как минимум одна role'

grep -qs 'simulate_failure' "$STAGE_VARS" \
  || fail 'переменная simulate_failure должна быть задана в host_vars/stage.yml'
grep -qs 'simulate_failure' "$PROD_VARS" \
  || fail 'переменная simulate_failure должна быть задана в host_vars/prod.yml'
ok 'simulate_failure задана в host_vars для stage и prod'

compose_failure_template=''
while IFS= read -r template; do
  if grep -q 'simulate_failure' "$template" && grep -Eq 'ports?:' "$template"; then
    compose_failure_template="$template"
    break
  fi
done < <(find "$ROLES_DIR" -type f \( -name '*.j2' -o -name '*.jinja' -o -name '*.jinja2' \) -print)

[ -n "$compose_failure_template" ] \
  || fail 'не найден Compose-шаблон, где simulate_failure влияет на секцию ports'
ok 'simulate_failure используется в шаблоне с публикацией порта'

if grep -RInE \
  'ansible_connection:[[:space:]]*ssh|ansible_host:[[:space:]]*([0-9]{1,3}\.){3}[0-9]{1,3}|(^|[[:space:]])/opt/|systemd' \
  "$ANSIBLE_DIR/ansible.cfg" \
  "$ANSIBLE_DIR/inventory" \
  "$ANSIBLE_DIR/playbooks" \
  "$ANSIBLE_DIR/roles" >/dev/null 2>&1; then
  fail 'обнаружены признаки удалённого SSH/systemd-сценария; обязательная версия ДЗ выполняется локально'
fi
ok 'явные признаки SSH/systemd-сценария не обнаружены'

printf '\nБазовая проверка ДЗ 3 пройдена.\n'
printf 'Живым запуском отдельно проверьте:\n'
printf '  1) deploy stage/prod на 1.0.0;\n'
printf '  2) идемпотентность обычного запуска;\n'
printf '  3) успешный update stage до 1.1.0;\n'
printf '  4) update prod до 1.1.0 с simulate_failure=true и отсутствие опубликованного proxy/frontend порта;\n'
printf '  5) автоматический rollback prod до 1.0.0 с восстановлением readiness;\n'
printf '  6) сохранность данных PostgreSQL.\n'
