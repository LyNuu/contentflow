# Отчёт по ДЗ 2

Заполняется после выпуска `1.0.0` и `1.1.0`.

## Краткое описание решения

Опишите:

- как запускается release workflow;
- откуда берутся version и source commit, встроенные при сборке;
- под какую архитектуру собран образ (`linux/amd64` или `linux/arm64`) и как платформа задана через Buildx;
- как хранятся секреты;
- выполнены ли задания со звездочкой.

## Выпущенные версии

| Version | Source commit | Image tag | Image digest | Platform |
|---|---|---|---|---|
| `1.0.0` |  |  |  |  |
| `1.1.0` |  |  |  |  |

В описании соответствующего Gitea Release должны быть:

```text
APP_IMAGE=gitmo.openintegration.inc/<ваш_логин>-org/contentflow
RELEASE_VERSION=<version>
SOURCE_COMMIT=<commit>
APP_IMAGE_DIGEST=sha256:...
```
