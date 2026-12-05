# Загрузка на GitHub с сохранением коммитов

1. Распакуй архив целиком. Внутри уже находится локальный Git-репозиторий с последовательными коммитами.
2. Репозиторий уже создан: https://github.com/sulumate/sdp_ass4_Sulukhan_Aizharykova_SE2529
3. Открой терминал в папке `online-order-facade` и выполни команды ниже. Адрес `origin` уже настроен.

```sh
git log --oneline
git remote -v
git push -u origin main
```

Не выполняй `git init` заново. Загрузка через кнопку Upload files не перенесёт подготовленную историю коммитов. Используй терминал либо Add Local Repository в GitHub Desktop.

Ссылка на GitHub уже вставлена в отчёт Word и PDF. После загрузки открой вкладку Actions и проверь результат Java 17 verification. Сдай отчёт и ссылку на репозиторий в Moodle.

Если обычная распаковка не сохранила историю Git, в архиве также есть `online-order-facade.bundle`. Восстановить проект можно так:

```sh
git clone online-order-facade.bundle online-order-facade-restored
cd online-order-facade-restored
git remote remove origin
git remote add origin https://github.com/sulumate/sdp_ass4_Sulukhan_Aizharykova_SE2529.git
git push -u origin main
```

Файл bundle содержит ту же историю коммитов. Его не нужно добавлять в репозиторий на GitHub.
