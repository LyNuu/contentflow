# k8s/

Сюда помещается решение ДЗ 4 для локального Kind-кластера.

Студент самостоятельно создаёт Kubernetes-манифесты и вспомогательные команды/скрипты, необходимые его решению.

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
