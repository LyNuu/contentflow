# Отчёт по ДЗ 2

Заполняется после выпуска `1.0.0` и `1.1.0`.

## Краткое описание решения

Опишите:

### как запускается release workflow;
- `ci.yaml` — запускается на push в `master`, и гоняет тесты (`./mvnw test`);
- `release.yaml` — запускается при публикации Gitea Release (`on: release: types: [published]`).

### откуда берутся version и source commit, встроенные при сборке;
- version = имя Git-тега релиза: `github.event.release.tag_name`;
- source commit = commit, на который указывает тег: `github.sha`.

### под какую архитектуру собран образ (`linux/amd64` или `linux/arm64`) и как платформа задана через Buildx;
собран под `linux/amd64`. Платформа задаётся явно через Buildx: шаг `docker/setup-buildx-action`, затем `platforms: linux/amd64` в `docker/build-push-action`.
### как хранятся секреты;
- `REGISTRY_USER` — логин;
- `REGISTRY_TOKEN` — персональный токен с правом `package: read/write`.
### выполнены ли задания со звездочкой;
нет;(

### Пинг `api/version` :
![img_1.png](img_1.png)
![img.png](img.png)
## Выпущенные версии

| Version | Source commit | Image tag | Image digest | Platform |
|---|---|---|---|---|
| `1.0.0` | 154028665d89404c54fd51ed2046c05cf4558f2e | `gitmo.openintegration.inc/lshilin-org/contentflow:1.0.0` | sha256:eb2cdb1eb57c1f2759282278b618f3012e6fa1c4ae03d0c7dde2a506529caf6b | linux/amd64 |
| `1.1.0` | f829f02ef269f46a8a3f05dcef8c9f838644b87d | `gitmo.openintegration.inc/lshilin-org/contentflow:1.1.0` | sha256:1605ff1142e092b432091bbd0e5888f1fb45a3f96107bda20f8659aff835a78d | linux/amd64 |

В описании соответствующего Gitea Release должны быть:

```text
APP_IMAGE=gitmo.openintegration.inc/<ваш_логин>-org/contentflow
RELEASE_VERSION=<version>
SOURCE_COMMIT=<commit>
APP_IMAGE_DIGEST=sha256:...
```
