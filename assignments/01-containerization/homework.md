# Отчёт по ДЗ 1

## Запуск

    docker compose up -d --build

Сборка с commit (Git Bash):

    BUILD_COMMIT=$(git rev-parse --short HEAD) docker compose build
    docker compose up -d

PowerShell:

    $env:REVISION = "1.2.0"; $env:BUILD_COMMIT = git rev-parse --short HEAD
    docker compose build
    docker compose up -d

Версия задаётся в `compose.yaml` (`REVISION`) и передаётся в Maven как `-Drevision`, commit — как `-Dbuild.commit`. В `.env` они не задаются.

## Проверка

    docker compose ps
    curl --fail http://localhost:8080/actuator/health/readiness
    bash assignments/01-containerization/check.sh

## Остановка и очистка

    docker compose down       # остановить, данные БД сохраняются
    docker compose down -v    # полная очистка: удаляет volume с данными БД

## Выбор образов

- `eclipse-temurin:21.0.12.1_1-jdk-noble` — сборка: JDK 21 нужен для компиляции (проект требует Java 21+).
- `eclipse-temurin:21.0.12.1_1-jre-noble` — запуск: только JRE, образ меньше, нет компилятора и исходников. Ubuntu Noble содержит непривилегированного пользователя `ubuntu` (uid 1000), от него запускается приложение.
- `postgres:17.6-alpine` — стабильная ветка PostgreSQL, Alpine для малого размера.
- `nginx:1.31.6-alpine-slim` — proxy нужен только для `proxy_pass`, slim-вариант минимален.

Все версии зафиксированы, `latest` не используется.
