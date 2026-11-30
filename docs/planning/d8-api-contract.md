# Контракт Android D8

## Зафиксированные версии

На 29 ноября 2026 года базой Android служит OpenAPI `0.0.1` из коммита
`392bae4df7b87f79a990736ed34fa694f3bab8e6`. SHA-256 файла `api/openapi.yaml`
из дерева Git — `8c7ddb37e0d93d6ba5530ccf02b3a0ad8fbf9b5d388dfca07ec22569444619e7`.
Хеш считается по байтам Git blob. [OpenAPI D8](https://github.com/dejaview-nsu/dejaview-docs/blob/392bae4df7b87f79a990736ed34fa694f3bab8e6/api/openapi.yaml)

Обработчики сверены с backend `89f4d37120bb4b7bc02c4582dd186174e67390cd`.
Коммит развёрнутого backend неизвестен. Область D8 задана таблицей операций ниже.
[Регистрация маршрутов backend](https://github.com/dejaview-nsu/dejaview-backend/blob/89f4d37120bb4b7bc02c4582dd186174e67390cd/src/main.cpp)

## Поддерживаемые операции Android

Пути в таблице относительны к `/api/v1`. Для медиа Android передаёт одно
multipart-поле `file` с типом содержимого файла и cookie `dv_session`.
`movie_id` читается как JSON-число `int64`. Ключи `year`, `poster_url`
и `overview` в результатах поиска обязательны и допускают `null`.

| Владелец | HTTP | Успешный ответ и контрактные проверки |
| --- | --- | --- |
| Dev 1 | POST `/search/text` | 200, JSON с массивом `results` до 10 элементов. `HttpTextSearchTest` проверяет гостевой JSON, обязательные ключи, явные null, порядок, 429 и 503. |
| Dev 2 | POST `/search/image` | 200, 0–1 фильм. `ImageBackendTest` и `MediaResultsTest` проверяют multipart, пустой результат, int64, nullable-поля и ошибки 401/413/415/422/503. |
| Dev 2 | GET `/users/me/lists/{list_type}` | 200, `movies,total`, 24 на страницу. `BackendLibrarySourceTest` и `LibraryJsonTest` проверяют шесть сортировок, границы страниц и форму элемента. |
| Dev 2 | GET `/users/me/movies/{movie_id}` | 200, `want_to_watch,watched,user_rating`. `LibraryJsonTest` проверяет явный null и наличие ключа оценки. |
| Dev 2 | PUT и DELETE `/users/me/lists/{list_type}/{movie_id}` | 204, пустое тело. `BackendLibrarySourceTest` проверяет оба метода, пустые тела и смену сессии. |
| Dev 2 | PUT и DELETE `/movies/{movie_id}/rating` | 204, пустой ответ. PUT передаёт `score` от 1 до 10, DELETE не передаёт тело. `BackendRatingTest` проверяет методы, повторы и 400/401/404. |
| Dev 3 | POST `/search/video` | 200, 0–1 фильм. Android использует общий потоковый multipart-адаптер. `MediaUploadTest` проверяет путь, cookie, MIME и форму результата. |
| Dev 4 | POST `/search/audio` | 200, 0–1 фильм. `AudioUploadTest` проверяет multipart WAV, отмену и инвалидацию по 401. |
| Dev 4 | POST `/auth/login`, GET `/auth/session`, POST `/auth/logout` | 200, 200 и 204 соответственно. `HttpSessionTest` проверяет cookie, восстановление, 401 и ответы CAPTCHA. |
| Dev 4 | POST `/auth/register`, POST `/auth/resend-confirmation` | 201 и 202 с `resend_after`. `HttpSessionTest` проверяет форму, отсутствие обязательного ключа и 429. |
| Dev 4 | POST `/auth/confirm-email`, POST `/auth/password-reset/complete` | 200 с сессией. `HttpSessionTest` проверяет cookie, истёкшую ссылку и ответ после выхода. |
| Dev 4 | POST `/auth/password-reset/request`, POST `/auth/password-reset/check` | 202 и 204. `HttpSessionTest` проверяет поля запроса и ответы. |

Таблица учитывает операции, вошедшие в Android `main` в `d53c87c`.
У `GET /movies/{movie_id}` (Dev 1) есть обработчик backend, а Android-модуль
`movies` пока содержит заготовку. Для полной карточки нужно проверить
`average_rating` и `ratings_count` после записи и удаления оценки.

## Результаты стенда

| Дата | Операция | Ожидалось | Получено |
| --- | --- | --- | --- |
| 28.11.2026 | POST `/search/text` | 200, до 10 результатов со всеми обязательными ключами | 200, 10 результатов, ключи присутствовали. |
| 28.11.2026 | POST `/auth/login`, GET `/auth/session`, POST `/auth/logout` | Вход, восстановление сессии по cookie, выход | Сценарий прошёл в `prodDebug` на Android 15. Коды отдельных ответов не записаны. |
| 28.11.2026 | POST `/search/audio` | WAV в multipart, выдача | Синтетический WAV отправлен, открылась общая выдача. Код ответа не записан. |
| 29.11.2026 | POST `/search/image`, GET и PUT/DELETE списков, GET personal state, PUT/DELETE оценки | 200/204, schema, пагинация и независимые оценки и списки | **NOT RUN**. В рабочем окружении отсутствуют origin стенда и тестовый аккаунт. |
| 30.11.2026 | GET карточки, POST `/search/video`, регистрация, подтверждение и восстановление | Успех по указанным схемам | **NOT RUN**. Для карточки также нужен адаптер Dev 1. |

Исторические проверки Dev 1 и Dev 4 выполнены до сверки D8. Деплой
на момент этих запусков неизвестен. [Реестр проверки стенда](api-readiness.md#реестр-проверки-стенда)

## Повторный smoke на стенде

1. Укажите командный HTTPS origin и используйте выделенный тестовый аккаунт.
   Запишите дату и backend build, если стенд его сообщает. Для авторизации и
   аудио используйте [стендовый Android-тест](../../README.md).
2. Проверьте гостевые `GET /auth/session` (401) и `POST /search/text`
   (200). Для изображения и видео подготовьте синтетические PNG и MP4
   командой `python scripts/generate_media_fixtures.py` с FFmpeg в PATH.
   Проверьте `200` с `results`, затем запрос без файла с действующей
   сессией (`400 FILE_REQUIRED`, `field=file`).
3. В обоих списках сравните страницы 1 и 2 по `movies,total` и одному
   `sort`. На согласованном тестовом фильме проверьте PUT и DELETE отметки
   и оценки, пустые 204 и фактическое состояние через GET. Повторите PUT
   с тем же значением. После проверки восстановите исходное состояние.
4. Запишите метод и путь-шаблон, статус, схему и результат. Храните
   cookie, адрес стенда и сырые ответы локально. В CI работают синтетические
   fixtures и MockWebServer.
