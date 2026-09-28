# Контракт учебного приложения

Этот документ фиксирует интерфейс между приложением и инфраструктурными решениями.
Docker Compose, CI, Ansible и Kubernetes должны использовать один и тот же контракт.

## Сборка

Linux, macOS и WSL2:

```bash
./mvnw clean test
./mvnw clean package
```

В Windows PowerShell используются те же цели через `.\mvnw.cmd`.

Версию можно задать явно: `./mvnw -Drevision=1.1.0 clean package`. По умолчанию
используется `${revision}` из `pom.xml` (`1.0.0`).

Результат сборки: исполняемый JAR в `target/`.

## Порт и URL

- HTTP-порт приложения внутри контейнера: `8080`;
- главная страница: `/`;
- сведения о сборке и окружении: `/api/version`;
- общий health: `/actuator/health`;
- liveness: `/actuator/health/liveness`;
- readiness: `/actuator/health/readiness`;
- Prometheus metrics: `/actuator/prometheus`;

## Профили базы данных

Без профиля приложение использует H2 и подходит для нативного запуска и быстрых тестов.
В контейнерном и оркестрационном сценарии используется профиль `postgres`:

```text
SPRING_PROFILES_ACTIVE=postgres
```

Readiness включает проверку подключения к базе данных. Поэтому работающий процесс JVM при
недоступной PostgreSQL не считается готовым обслуживать запросы.

## Идентичность сборки

`/api/version` возвращает:

- `version` - версию Maven-проекта, записанную в JAR при сборке. Задаётся свойством `${revision}`
  (по умолчанию `1.0.0`) и переопределяется при сборке: `-Drevision=X.Y.Z`;
- `commit` - Git commit, переданный процессу сборки как `build.commit` (`unknown`, если он не был передан);
- `environment` - логическое окружение текущего запуска.

`version` и `commit` являются build metadata и не читаются из runtime environment. `.env`,
Docker Compose, Ansible и Kubernetes не должны переопределять их.

## Переменные окружения

| Переменная | Назначение | Значение по умолчанию |
|---|---|---|
| `APP_ENVIRONMENT` | логическое окружение | `local` |
| `DB_HOST` | адрес PostgreSQL | `localhost` |
| `DB_PORT` | порт PostgreSQL | `5432` |
| `DB_NAME` | имя БД | `contentflow` |
| `DB_USER` | пользователь БД | `contentflow` |
| `DB_PASSWORD` | пароль БД | `contentflow` |

## Критерий готовности

Запущенный экземпляр приложения считается готовым обслуживать запросы, когда

```bash
curl --fail http://localhost:8080/actuator/health/readiness
```

завершается кодом `0`, а ответ содержит состояние `UP`.

## Smoke test

```bash
curl --fail http://localhost:8080/actuator/health/readiness
curl --fail http://localhost:8080/api/version
curl --fail http://localhost:8080/
```

Инфраструктурное решение может использовать тот же сценарий после deploy.
