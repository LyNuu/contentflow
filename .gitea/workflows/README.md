# .gitea/workflows/

Здесь размещаются workflow-файлы Gitea Actions для ДЗ 2.

Обязательная модель:

```text
push в master
  ↓
test

release/tag X.Y.Z
  ↓
test
  ↓
build once
  ↓
push :X.Y.Z + digest
```

Не нужно переносить JAR-файл или контейнерный образ между независимыми workflow.
Релизный workflow сам выполняет обязательную цепочку проверки, сборки и публикации.

Учётные данные registry и другие секретные значения не должны храниться
в репозитории.

Полные требования - в
[`assignments/02-ci-release/README.md`](../../assignments/02-ci-release/README.md).
