# Учебная архитектура

## ДЗ 1

```text
браузер → proxy (Nginx) → app (ContentFlow) → db (PostgreSQL)
```

Снаружи публикуется только proxy. База данных и приложение доступны только внутри сети
Compose. Данные PostgreSQL находятся в именованном volume.

## ДЗ 2

```text
source commit
  ↓
Gitea Release / release tag
  ↓
test
  ↓
build once
  ↓
release image :X.Y.Z + digest
  ↓
deploy many
```

К сдаче опубликованы `1.0.0` и `1.1.0`.

Для каждого релиза фиксируются:

```text
APP_IMAGE
RELEASE_VERSION
SOURCE_COMMIT
APP_IMAGE_DIGEST
```

Образ собирается под архитектуру процессора рабочей станции (`linux/amd64` или
`linux/arm64`) через Buildx и запускается на этой же машине в ДЗ 3 и ДЗ 4.
Учебные Gitea Runner работают на `linux/amd64`; сборка `linux/arm64` для Apple
Silicon выполняется через Buildx и QEMU.

Дополнительный вариант (по желанию) - Pull Request CI до merge.

Ещё один дополнительный вариант (по желанию) - автоматическая запись release metadata
в Gitea Release.

## ДЗ 3

```text
Ansible на рабочей станции
        ↓ ansible_connection=local
stage Compose project + prod Compose project
        ↓
опубликованные образы 1.0.0 / 1.1.0
```

Один `deploy.yml` приводит выбранное окружение к требуемой версии. Первоначальный
deploy и update используют один и тот же механизм.

Проверочный сценарий:

```text
stage: 1.0.0 -> 1.1.0 -> readiness OK

prod:  1.0.0 (исходный релиз) -> readiness OK
```

Настройки окружений задаются через inventory и `host_vars`. Ansible формирует
Compose-файл из шаблона; каталог готового файла выбирает студент. Окружения
изолируются Compose project names, внешними портами, сетями и volumes.
Настройки приложения передаются по контракту, version/commit сохраняются из образа.

Readiness обоих окружений проверяется Ansible с рабочей станции через
опубликованные порты proxy/frontend; результат влияет на успешность playbook.
До обновления создайте контрольную запись через веб-интерфейс ContentFlow
в `stage` на версии `1.0.0` и покажите её. После успешного обновления до `1.1.0`
проверьте `/api/version` и покажите, что эта же запись сохранилась и доступна
в веб-интерфейсе `stage`. Повторное применение достигнутого состояния
идемпотентно. `prod` остаётся доступен на исходном релизе `1.0.0`;
проверьте его readiness и `/api/version` отдельно.

Функциональность приложения в релизах `1.0.0` и `1.1.0` может не различаться:
в ДЗ 3 проверяется процесс доставки опубликованного релиза.

Новый образ в ДЗ 3 не собирается: используются релизные образы,
опубликованные в ДЗ 2.

## ДЗ 4

```text
Kind cluster
  Deployment: две реплики ContentFlow
  Service: доступ внутри кластера
  PostgreSQL с persistent storage
  ConfigMap + Secret
```

Kubernetes использует опубликованные в ДЗ 2 образы `1.0.0` и `1.1.0`;
новый build для Kubernetes не требуется.

Для проверки выполняются update `1.0.0 → 1.1.0`
и rollback `1.1.0 → 1.0.0`.
