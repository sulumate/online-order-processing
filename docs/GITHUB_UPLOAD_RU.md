# Загрузка на GitHub с сохранением коммитов

1. Распакуй архив целиком. Внутри уже находится локальный Git-репозиторий с последовательными коммитами.
2. Создай на GitHub пустой репозиторий. Не добавляй README, лицензию или gitignore при создании.
3. Открой терминал в папке `online-order-facade` и выполни команды ниже, заменив адрес своим.

```sh
git log --oneline
git remote add origin https://github.com/sulumate/REPOSITORY_NAME.git
git push -u origin main
```

Не выполняй `git init` заново. Загрузка через кнопку Upload files не перенесёт подготовленную историю коммитов. Используй терминал либо Add Local Repository в GitHub Desktop.

После загрузки вставь настоящий URL в поле GitHub repository в отчёте Word. Открой DOCX в Word и экспортируй обновлённый PDF. Сдай отчёт и ссылку на репозиторий в Moodle.

Если обычная распаковка не сохранила историю Git, в архиве также есть `online-order-facade.bundle`. Восстановить проект можно так:

```sh
git clone online-order-facade.bundle online-order-facade-restored
cd online-order-facade-restored
git remote remove origin
git remote add origin https://github.com/sulumate/REPOSITORY_NAME.git
git push -u origin main
```

Файл bundle содержит ту же историю коммитов. Его не нужно добавлять в репозиторий на GitHub.
