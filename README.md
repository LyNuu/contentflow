## Основные документы

- [`docs/application-contract.md`](docs/application-contract.md) - контракт приложения;
- [`docs/release-contract.md`](docs/release-contract.md) - build once → deploy many;
- [`docs/architecture.md`](docs/architecture.md) - сквозная архитектура ДЗ 1–4;
- [`assignments/README.md`](assignments/README.md) - этапы курса, где описаны домашние задания.

## Контент в прод

Учебное Spring Boot-приложение для сквозного DevOps-курса. Предметная область - управление
авторами, цифровыми каналами и контент-планом. Репозиторий содержит приложение и стабильный
runtime-контракт, но намеренно не содержит готовых решений Docker Compose, Gitea Actions,
Ansible и Kubernetes.

## Быстрый запуск

Базовое рабочее место курса использует JDK 21 (или новее). Приложение собрано на Spring Boot 4.1.0.
Maven запускается через Maven Wrapper,
который входит в репозиторий и фиксирует используемую версию Maven; отдельная установка Maven
не требуется.

Linux, macOS и WSL2:

```bash
./mvnw clean test
./mvnw spring-boot:run
```

Windows PowerShell:

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```

Откройте <http://localhost:8080> и проверьте readiness:

```bash
curl --fail http://localhost:8080/actuator/health/readiness
```

В Windows PowerShell 5.1 используйте `curl.exe` вместо `curl`.

Нативный режим использует H2. В домашних работах приложение переводится на PostgreSQL.

## Рабочее место к первой практике

Для курса нужны Git, **JDK 21 (или новее)**, `curl`, Docker Desktop и Docker Compose v2.
Для Windows также требуется WSL2.

1. Создайте удобную рабочую директорию для учебных репозиториев.
2. Установите JDK 21 (или новее) через пакетный менеджер вашей системы (`winget`, `apt`, `dnf`, `brew`) либо скачайте с сайта <https://openjdk.org/>.
3. Установите Git: <https://git-scm.com/>.
4. Убедитесь, что команда `curl` доступна в используемой среде; при необходимости установите её через пакетный менеджер системы.
5. Установите Docker Desktop. Для Windows и macOS используйте официальный сайт <https://www.docker.com/>. Для Ubuntu используйте официальную инструкцию Docker: <https://docs.docker.com/desktop/setup/install/linux/ubuntu/>. Docker должен работать с Linux-контейнерами.
6. Шаблон учебного проекта находится в организации <https://gitmo.openintegration.inc/course-materials>
   — репозиторий `contentflow-devops-2026`. Создайте из него свою копию: откройте шаблон и нажмите
   **Use this template**; в поле **Owner** выберите вашу организацию `<ваш_логин>-org`, **Repository Name**
   укажите `contentflow`, отметьте **Git Content (Default Branch)** и нажмите **Create Repository**.
7. Клонируйте свою копию репозитория в рабочую директорию:

```bash
git clone https://gitmo.openintegration.inc/<ваш_логин>-org/contentflow.git
cd contentflow
```

Проверка базовых инструментов:

```bash
java -version
javac -version
git --version
curl --version
docker version
docker compose version
```

В Windows PowerShell 5.1 для проверки используйте `curl.exe --version`.

Проверка Maven Wrapper в Linux, macOS или WSL2:

```bash
./mvnw -version
```

В Windows PowerShell используйте `.\mvnw.cmd -version`.

Проект компилируется в байткод Java 21 (`--release 21`), **поддерживаемый baseline курса - JDK 21 (или новее)**.
Если Maven Wrapper не видит JDK, проверьте `PATH` и при необходимости задайте `JAVA_HOME` на каталог JDK 21.

> **Windows.** WSL2 входит в базовую среду курса. Docker Desktop должен работать с Linux containers через WSL2 backend, а интеграция с используемым WSL2-дистрибутивом должна быть включена. В ДЗ 3 Ansible запускается из WSL2 как управляющего узла. Выданные `*.sh`-скрипты самопроверки также можно запускать из WSL2.

Приложение показывает по `/api/version` версию и Git commit, записанные в build metadata, а
также текущее окружение. Версию и commit нельзя подменить через `.env` или переменные запуска.
Для обновления в ДЗ 3 и обновления/отката в ДЗ 4 используются обязательные
релизы `1.0.0` и `1.1.0`, выпускаемые в ДЗ 2.
