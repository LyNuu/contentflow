# k8s/

Манифесты развёртывают ContentFlow и PostgreSQL в отдельном namespace `contentflow`.
Порядок применения, создание секретов и демонстрация сценариев описаны в
[отчёте по ДЗ 4](../assignments/04-kubernetes/homework.md).

| Файл | Назначение |
|---|---|
| `kind.yaml` | Конфигурация локального Kind с HTTP на `127.0.0.1:8084` |
| `namespace.yaml` | Namespace приложения |
| `configmap.yaml` | Профиль Spring, окружение и открытые параметры подключения к БД |
| `db-secret.yaml` | Шаблон Secret для пароля PostgreSQL, который заполняется при развёртывании |
| `postgres.yaml` | Headless Service, StatefulSet и шаблон PVC |
| `contentflow.yaml` | Deployment, ClusterIP Service и Ingress приложения |

Проверяемый контракт:

- ContentFlow работает через Deployment с несколькими репликами и Service;
- доступ снаружи - через Ingress с nginx Ingress Controller (`ingressClassName: nginx`);
- образ доставляется только pull-ом из Gitea Container Registry через `imagePullSecrets`; `kind load docker-image` не используется;
- runtime-конфигурация отделена от image;
- настроены probes и resource requests/limits;
- PostgreSQL развёрнут в локальном Kind-кластере как StatefulSet с постоянным хранилищем (`volumeClaimTemplates`), приложение подключено к нему;
- используются опубликованные в ДЗ 2 образы `1.0.0` и `1.1.0` без пересборки;
- демонстрируются replacement Pod, rolling update `1.0.0 → 1.1.0` и rollback `1.1.0 → 1.0.0`.

Namespace не является обязательным; при использовании задавайте его согласованно во всех объектах. Базовая самопроверка манифестов: `bash assignments/04-kubernetes/check.sh`.

Требуется учебное локальное решение с сохранением данных PostgreSQL между пересозданиями Pod; production-grade HA, backup и отказоустойчивая storage-архитектура не требуются. Полные требования - в [`assignments/04-kubernetes/README.md`](../assignments/04-kubernetes/README.md).
