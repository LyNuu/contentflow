# Отчёт по ДЗ 4

## Схема развёртывания

`127.0.0.1:8084 → Kind NodePort 30080 → ingress-nginx → Service contentflow:80 → 2 Pod ContentFlow:8080 → Service postgres:5432 → postgres-0 с PVC pgdata-postgres-0`.

Deployment начинает обновление с создания новой реплики (`maxSurge: 1`). Kubernetes ждёт её готовности и сохраняет две доступные реплики по стратегии `maxUnavailable: 0`. Liveness проверяет состояние приложения, readiness дополнительно проверяет подключение к PostgreSQL, а startup probe даёт JVM время запуститься.

Используются образы `linux/amd64` из [ДЗ 2](../02-ci-release/homework.md). Ссылки содержат тег и digest опубликованного артефакта. Kubelet обращается к Gitea Container Registry при каждом запуске Pod (`imagePullPolicy: Always`) и использует `imagePullSecrets`.

| Версия | Commit из `/api/version` | Digest опубликованного образа |
|---|---|---|
| `1.0.0` | `154028665d89404c54fd51ed2046c05cf4558f2e` | `sha256:eb2cdb1eb57c1f2759282278b618f3012e6fa1c4ae03d0c7dde2a506529caf6b` |
| `1.1.0` | `f829f02ef269f46a8a3f05dcef8c9f838644b87d` | `sha256:1605ff1142e092b432091bbd0e5888f1fb45a3f96107bda20f8659aff835a78d` |

## 1. Kind и Ingress Controller

Команды выполняются из корня репозитория в одном Bash-сеансе (на Windows подойдёт WSL2 с интеграцией Docker Desktop). Нужны Docker с Linux-контейнерами, Kind `v0.32.0`, `kubectl` версии `1.35.x`, `curl`, `jq`, `openssl` и токен Gitea с доступом на чтение пакета. Используется Kubernetes `1.35.5` из [релиза Kind](https://github.com/kubernetes-sigs/kind/releases/tag/v0.32.0).

```bash
set -euo pipefail

kind create cluster --name contentflow --config k8s/kind.yaml \
  --image kindest/node:v1.35.5@sha256:ce977ae6d65918d0b58a5f8b5e940429c2ce42fa3a5619ec2bbc60b949c0ac95 \
  --wait 5m
kubectl config use-context kind-contentflow

kubectl --context kind-contentflow apply -f \
  https://raw.githubusercontent.com/kubernetes/ingress-nginx/controller-v1.15.1/deploy/static/provider/baremetal/deploy.yaml
kubectl --context kind-contentflow -n ingress-nginx patch service ingress-nginx-controller \
  --type=strategic -p '{"spec":{"ports":[{"port":80,"nodePort":30080}]}}'
kubectl --context kind-contentflow -n ingress-nginx wait \
  --for=condition=complete job/ingress-nginx-admission-patch --timeout=5m
kubectl --context kind-contentflow -n ingress-nginx rollout status \
  deployment/ingress-nginx-controller --timeout=5m

k() { kubectl --context kind-contentflow --namespace contentflow "$@"; }
kubectl --context kind-contentflow apply -f k8s/namespace.yaml
k apply -f k8s/configmap.yaml
bash assignments/04-kubernetes/check.sh
```

Для требуемого заданием класса `nginx` используется [ingress-nginx v1.15.1](https://github.com/kubernetes/ingress-nginx/releases/tag/controller-v1.15.1). Порт привязан к localhost рабочей станции через `extraPortMappings` Kind.

## 2. Секреты и инициализация PostgreSQL

Пароль БД генерируется при первом развёртывании. При повторном запуске используется существующий Secret с паролем, с которым инициализирован PVC. Токен Gitea вводится скрыто при создании `gitea-registry`. Значения передаются по stdin и хранятся в Secret кластера.

```bash
k() { kubectl --context kind-contentflow --namespace contentflow "$@"; }
k get configmap contentflow

db_secret="$(k get secret contentflow-db --ignore-not-found -o name)"
if [[ -z "$db_secret" ]]; then
  db_template="$(k create --dry-run=client -f k8s/db-secret.yaml -o json)"
  openssl rand -hex 32 |
    jq -Rs --argjson template "$db_template" \
      '$template + {stringData: {DB_PASSWORD: rtrimstr("\n")}}' |
    k create -f -
  unset db_template
fi

registry_secret="$(k get secret gitea-registry --ignore-not-found -o name)"
if [[ -z "$registry_secret" ]]; then
  read -r -p 'Логин Gitea: ' registry_user
  read -r -s -p 'Токен Gitea с правом чтения пакета: ' registry_token
  printf '\n'
  [[ -n "$registry_user" && -n "$registry_token" ]]
  printf '%s:%s' "$registry_user" "$registry_token" |
    jq -Rs '{
      apiVersion: "v1", kind: "Secret", metadata: {name: "gitea-registry"},
      type: "kubernetes.io/dockerconfigjson",
      data: {".dockerconfigjson": ({auths: {"gitmo.openintegration.inc": {auth: @base64}}} | tojson | @base64)}
    }' |
    k create -f -
  unset registry_user registry_token
fi

k apply -f k8s/postgres.yaml
k rollout status statefulset/postgres --timeout=5m
k get pod postgres-0
k get pvc pgdata-postgres-0

db() {
  k exec -i postgres-0 -- sh -ec '
    PGPASSWORD="$POSTGRES_PASSWORD" exec psql -X -v ON_ERROR_STOP=1 \
      -h 127.0.0.1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" "$@"
  ' sh "$@"
}

{
  printf '%s\n' 'BEGIN;' 'SELECT pg_advisory_xact_lock(404);'
  printf '%s\n' "SELECT to_regclass('public.creators') IS NULL AS needs_init" '\gset' '\if :needs_init'
  cat src/main/resources/db/postgres/schema.sql src/main/resources/db/postgres/data.sql
  printf '\n%s\n' '\endif' 'COMMIT;'
} | db
```

Схема и начальные данные совпадают в обоих релизах. Инициализация выполняется одной транзакцией перед запуском Deployment. Проверка таблицы под блокировкой позволяет повторить команду без повторной загрузки данных и изменения последовательностей ID. `SPRING_SQL_INIT_MODE=never` в ConfigMap отключает автоматическую инициализацию на каждой реплике.

## 3. Первоначальный deploy и проверка доступа

```bash
k apply -f k8s/contentflow.yaml
k rollout status deployment/contentflow --timeout=10m
k get deployment,service,ingress,pods
k get endpointslice -l kubernetes.io/service-name=contentflow

# Прямой запрос к Service по DNS из кластера.
k run service-check --image=postgres:17.6-alpine --restart=Never --rm -i \
  --command -- wget -qO- http://contentflow/api/version
printf '\n'

base_url=http://127.0.0.1:8084
check_release() {
  k wait deployment/contentflow --for=jsonpath='{.status.readyReplicas}'=2 --timeout=5m
  curl -fsS --retry 12 --retry-all-errors --retry-delay 2 \
    "$base_url/actuator/health/readiness" |
    jq -e '.status == "UP" and .components.db.status == "UP"'
  curl -fsS "$base_url/actuator/health/liveness" | jq -e '.status == "UP"'
  curl -fsS "$base_url/api/version" |
    jq -e --arg version "$1" --arg commit "$2" \
      'select(.version == $version and .commit == $commit and .environment == "kind")'
}

commit_v1=154028665d89404c54fd51ed2046c05cf4558f2e
commit_v2=f829f02ef269f46a8a3f05dcef8c9f838644b87d
check_release 1.0.0 "$commit_v1"
curl -fsS "$base_url/" >/dev/null
```

Интерфейс приложения доступен в браузере по адресу <http://127.0.0.1:8084/>.

## 4. Восстановление Pod приложения

```bash
app_selector=app.kubernetes.io/name=contentflow
k get pods -l "$app_selector" -o wide
old_pod="$(k get pods -l "$app_selector" -o jsonpath='{.items[0].metadata.name}')"
k delete pod "$old_pod" --wait=true --timeout=2m
k wait deployment/contentflow --for=jsonpath='{.status.readyReplicas}'=2 --timeout=5m
test -z "$(k get pod "$old_pod" --ignore-not-found -o name)"
k get pods -l "$app_selector" -o wide
check_release 1.0.0 "$commit_v1"
```

## 5. Сохранность данных PostgreSQL

Проверка создаёт запись в таблице авторов и открывает её через Ingress. После пересоздания `postgres-0` сравниваются UID Pod, UID PVC и содержимое записи.

```bash
marker="Kind-PVC-$(date +%s)"
creator_id="$(printf '%s\n' \
  "INSERT INTO creators (first_name, last_name, alias, city, contact)" \
  "VALUES ('Kind', :'marker', :'marker', 'Local', '@kind') RETURNING id;" |
  db -v marker="$marker" -qAt)"
check_creator() {
  local stored_alias page
  stored_alias="$(printf '%s\n' "SELECT alias FROM creators WHERE id = :'id';" |
    db -v id="$creator_id" -qAt)"
  test "$stored_alias" = "$marker"
  page="$(curl -fsS "$base_url/creators/$creator_id")"
  grep -Fq "$marker" <<< "$page"
  printf 'Запись id=%s alias=%s доступна в PostgreSQL и через Ingress\n' "$creator_id" "$marker"
}
check_creator

old_db_uid="$(k get pod postgres-0 -o jsonpath='{.metadata.uid}')"
pvc_uid="$(k get pvc pgdata-postgres-0 -o jsonpath='{.metadata.uid}')"
k delete pod postgres-0 --wait=true --timeout=2m
k wait pod/postgres-0 --for=create --for=condition=Ready --timeout=5m
new_db_uid="$(k get pod postgres-0 -o jsonpath='{.metadata.uid}')"
printf 'PostgreSQL Pod UID: %s → %s\nPVC UID: %s\n' "$old_db_uid" "$new_db_uid" "$pvc_uid"
test "$old_db_uid" != "$new_db_uid"
test "$pvc_uid" = "$(k get pvc pgdata-postgres-0 -o jsonpath='{.metadata.uid}')"
check_release 1.0.0 "$commit_v1"
check_creator
```

## 6. Rolling update и rollback

Перед обновлением сохраняется текущая ревизия Deployment. В отдельном терминале можно наблюдать замену Pod через `kubectl --context kind-contentflow -n contentflow get pods -l app.kubernetes.io/name=contentflow -w`.

```bash
stable_revision="$(k get deployment contentflow -o jsonpath='{.metadata.annotations.deployment\.kubernetes\.io/revision}')"
next_image=gitmo.openintegration.inc/lshilin-org/contentflow:1.1.0@sha256:1605ff1142e092b432091bbd0e5888f1fb45a3f96107bda20f8659aff835a78d

k set image deployment/contentflow "contentflow=$next_image"
k rollout status deployment/contentflow --timeout=10m
k rollout history deployment/contentflow
k get pods -l "$app_selector" -o custom-columns=NAME:.metadata.name,IMAGE:.spec.containers[0].image
check_release 1.1.0 "$commit_v2"
check_creator

k rollout undo deployment/contentflow --to-revision="$stable_revision"
k rollout status deployment/contentflow --timeout=10m
k get pods -l "$app_selector" -o custom-columns=NAME:.metadata.name,IMAGE:.spec.containers[0].image
check_release 1.0.0 "$commit_v1"
check_creator
```

После отката ожидаются две готовые реплики версии `1.0.0`, исходный commit в `/api/version` и та же контрольная запись в PostgreSQL.

## 7. Очистка

Команда удаляет учебный кластер `contentflow` вместе с локальным томом PostgreSQL и секретами. Выполните её после проверки контрольной записи и фиксации результатов.

```bash
kind delete cluster --name contentflow
```

## Результат проверки

`kubeconform -strict` подтвердил соответствие всех восьми объектов схемам Kubernetes 1.35.5. Bash проверил синтаксис блоков команд.

В локальной Ubuntu/WSL2 кластер `kind-contentflow` успешно создан. Deployment контроллера ingress-nginx стал доступен, Service контроллера получил NodePort 30080. Штатный `check.sh` успешно выполнил client-side dry-run и проверки обязательных объектов и параметров.

Создан Secret `gitea-registry`. PostgreSQL запущен, `postgres-0` показал `1/1 Running`, PVC `pgdata-postgres-0` на 1 GiB перешёл в `Bound`. Транзакция создания схемы и загрузки начальных данных завершилась `COMMIT`.

Первоначальный rollout ContentFlow завершился успешно. Deployment показал `2/2` готовых реплик, EndpointSlice содержал два адреса. Запрос к Service из кластера и запрос через Ingress вернули `1.0.0`, commit `154028665d89404c54fd51ed2046c05cf4558f2e` и окружение `kind`. Проверки readiness (включая PostgreSQL) и liveness вернули `UP`.

После удаления `contentflow-6d59cb859c-7w9dj` Deployment создал `contentflow-6d59cb859c-v7vrn`. Вместе с `contentflow-6d59cb859c-fj76b` он показал `1/1 Running`. Readiness и liveness снова вернули `UP`, через Ingress по-прежнему доступен релиз `1.0.0`.

Контрольная запись `id=11`, `alias=Kind-PVC-1796684544` была доступна в PostgreSQL и через Ingress до и после пересоздания `postgres-0`. UID Pod сменился с `7a9ce2c5-03fb-4578-a134-44bdf0b389d1` на `ad7f3b38-0c26-4b92-a5b4-ff0070c6d708`. UID PVC остался `eafc9845-24e3-404b-9bd3-82e85232e2e4`.

Rolling update `1.0.0 → 1.1.0` завершился успешно. Оба Pod запустились с опубликованным образом `1.1.0` по digest из ДЗ 2. `/api/version` вернул `1.1.0`, commit `f829f02ef269f46a8a3f05dcef8c9f838644b87d` и окружение `kind`.

Rollback `1.1.0 → 1.0.0` через `kubectl rollout undo` завершился успешно. Оба Pod вернулись на опубликованный образ `1.0.0` по исходному digest. `/api/version` вернул `1.0.0`, commit `154028665d89404c54fd51ed2046c05cf4558f2e` и окружение `kind`. После каждого переключения Deployment показал две готовые реплики, readiness и liveness вернули `UP`, запись `id=11` была доступна в PostgreSQL и через Ingress.

![img.png](img.png)

![img_1.png](img_1.png)

![img_2.png](img_2.png)

![img_3.png](img_3.png)

![img_4.png](img_4.png)
