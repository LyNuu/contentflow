# Сквозные этапы проекта

Стартовый репозиторий (шаблон) размещён в организации <https://gitmo.openintegration.inc/course-materials>
— это `contentflow-devops-2026`. Для выполнения домашних заданий создайте собственную копию в вашей
организации формата `<ваш_логин>-org`: откройте шаблон и нажмите **Use this template**, в поле
**Owner** выберите `<ваш_логин>-org`, **Repository Name** укажите `contentflow` и нажмите
**Create Repository**. Все изменения для сдачи выполняются в собственной копии репозитория.

1. [`01-containerization`](01-containerization/README.md) - локальный стек `proxy → app → db`.
2. [`02-ci-release`](02-ci-release/README.md) - автоматическая проверка и выпуск образа.
3. [`03-ansible`](03-ansible/README.md) - локальные stage/prod через Ansible.
4. [`04-kubernetes`](04-kubernetes/README.md) - тот же релиз в Kind.

Результат каждого этапа используется следующим. Не создавайте отдельный Dockerfile или
отдельный образ для Ansible и Kubernetes.

## Баллы

| Этап | Баллы |
|---|---:|
| [01-containerization](01-containerization/README.md) - воспроизводимое локальное окружение | 18 |
| [02-ci-release](02-ci-release/README.md) - автоматическая проверка и выпуск образа | 20 |
| [03-ansible](03-ansible/README.md) - локальные stage/prod через Ansible | 22 |
| [04-kubernetes](04-kubernetes/README.md) - тот же релиз в Kind (экзамен) | 22 |
| **Итого по домашним работам** | **82** |

Детальная разбалловка «за что» - в README каждого этапа. Вместе с баллами за посещение 8 лекций и
практики 1 (18 баллов) максимум по курсу - 100 баллов.
