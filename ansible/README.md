# ansible/

Для ДЗ 3 в starter repository уже выдана базовая структура:

```text
ansible/
├── ansible.cfg
├── requirements.yml
├── inventory/
│   ├── hosts.yml
│   └── host_vars/
├── playbooks/
└── roles/
```

Используйте эти каталоги как структуру решения:

- `inventory/hosts.yml` - выданный local inventory для `stage` и `prod`;
- `playbooks/deploy.yml` - единая обязательная точка входа;
- `roles/` - roles решения;
- `requirements.yml` - зависимости Ansible, если они нужны выбранному решению.

Один `deploy.yml` должен обслуживать первоначальный deploy, update и обработку
неуспешного update. Отдельный `playbooks/rollback.yml` не требуется.

В `ansible.cfg` уже настроены `inventory = inventory/hosts.yml` и
`roles_path = roles`. Команды Ansible выполняются с рабочим каталогом `ansible/`.

До начала работы установите Ansible удобным для вашей системы способом. Это может
быть системный пакетный менеджер, Homebrew, WSL2, Conda, Python virtual environment
или другой подход. Важно, чтобы были доступны `ansible-playbook`,
`ansible-inventory` и необходимые вашему решению collections.

Выданный `requirements.yml` можно использовать для установки зависимостей,
но способ подготовки Ansible-окружения не является частью ДЗ.

Для сценариев ДЗ используются релизы `1.0.0` и `1.1.0`, опубликованные в ДЗ 2.

## Deploy и update

Не ищите отдельную реализацию update. Один и тот же playbook приводит окружение
к требуемой версии:

```text
приложения нет + target 1.0.0 -> deploy
запущена 1.0.0 + target 1.1.0 -> update
```

В ДЗ 3 не требуется функционального различия между `1.0.0` и `1.1.0`:
они могут одинаково вести себя для пользователя. Проверяется сам процесс доставки
разных опубликованных релизов.

## Имитация отказа и rollback

В `host_vars` задаётся:

```yaml
simulate_failure: false
```

`stage` всегда обновляется с `simulate_failure=false`.

Для проверки rollback у `prod` перед попыткой update до `1.1.0` устанавливается
`simulate_failure: true`. Эта переменная должна использоваться в Compose-шаблоне:
при `true` наружу не публикуется порт proxy/frontend. Readiness проверяется с
рабочей станции через этот порт и должна завершиться ошибкой.

Java-код приложения для имитации отказа не изменяется.

После ошибки тот же запуск `deploy.yml` автоматически возвращает `prod` на
`1.0.0`, рендерит Compose уже с `simulate_failure=false`, возвращает публикацию
порта и повторно проверяет readiness.

После rollback данные PostgreSQL должны сохраниться.

## Архитектура образа

Используйте опубликованный в ДЗ 2 релиз без пересборки. Образ собран под
архитектуру процессора вашей рабочей станции (`linux/amd64` или `linux/arm64`),
поэтому Docker запускает его напрямую, без указания `platform`.

На Windows Ansible может запускаться из WSL2 как управляющий узел; Docker Engine
остаётся локальным Docker Desktop.

Полные требования - в
[`assignments/03-ansible/README.md`](../assignments/03-ansible/README.md).
