# Автоматическая приёмка

Цель — автоматически проверять каждое включённое требование и риск изменённого поведения. Число тестов и процент покрытия сами по себе не подтверждают корректность. Задача содержит таблицу `AC → тест → результат`; для непроверяемого здесь пункта указываются причина, владелец и оставшийся способ проверки.

| Изменение | Автоматические проверки |
| --- | --- |
| Domain/правило | Границы, invalid input, каждый исход правила; regression для исправленного бага |
| ViewModel | UiState, success/empty/error/retry/cancel, двойное действие, поздний ответ, restoration |
| HTTP/mapper | Реальный parser + MockWebServer, schema/null/204/errors, pagination, cookies/cancel |
| Room/storage | Реальный adapter, account isolation, миграции и очистка |
| Compose | Semantics, navigation, loading/error/empty, доступность, screenshot diff |
| Media/security | Lifecycle, provider/permissions, recorder, Keystore; instrumentation/device сценарии |
| Общий контракт | Все потребители, Fake/real, DI и обе demo/prod сборки |
| Документы/инструменты | Ссылки, privacy, metadata skills, тесты изменённых скриптов |

Тесты не зависят от живого интернета, реального времени и личных данных. Использовать управляемые dispatcher/clock и синтетические fixtures. Изменённый баг воспроизводится до исправления, когда это возможно. Не тестировать приватные детали вместо наблюдаемого результата. Не добавлять бессмысленные тесты на getters ради процента.

## Политика покрытия после scaffold

Dev 2 настраивает совместимый инструмент покрытия после проверки зависимостей. Стартовая политика проекта: **не менее 85% строк и 80% ветвей для hand-written domain/data/ViewModel**, без снижения существующего покрытия. Для каждого изменённого бизнес-правила и обработчика ошибки нужен сценарий независимо от общего процента. Сгенерированный код, декларативный DI и preview исключаются явно; production logic, сложные ветви и неудобные классы исключать нельзя. Compose проверяется поведенчески и screenshot-тестами, а не только line coverage. Если выбранный инструмент не умеет достоверно считать branch coverage, gate остаётся незавершённым до выбора поддерживаемого решения, а метрика не объявляется выполненной.

Новые screenshot baselines впервые просматриваются глазами. Последующие изменения автоматически сравниваются; agent проверяет diff, не принимает новую базу только ради зелёного CI. Для аппаратных свойств и live CAPTCHA остаются целевые проверки, которые нельзя честно заменить mock. Ручное ревью желательно, но не является обязательным условием выполнения задачи в этой части проекта.

## Единая команда

```text
python scripts/quality_gate.py
python scripts/quality_gate.py --scope repository
python scripts/quality_gate.py --scope android
python scripts/quality_gate.py --scope android --ui
```

Автовыбор включает Android gate, если появился wrapper или Kotlin/Java source вне игнорируемых каталогов. Repository scope проверяет только пакет документов/инструментов и всегда так помечается. Android scope без scaffold или настройки возвращает ошибку, не зелёный результат. Перед первым запуском тестов extractor установить его зависимости через `npm ci --prefix tools/design --ignore-scripts`.

`config/quality-gate.json` содержит команды скелета для форматирования, Android Lint, проверки Gradle-графа, JVM-тестов маршрутов, JaCoCo и сборки двух вариантов. GitHub Actions запускает gate по умолчанию. Для прогона connected-тестов обоих вариантов используйте `--ui` с подключённым устройством или эмулятором. По мере появления модулей с логикой добавляйте их тесты и задачи покрытия в gate. Gate требует ненулевое число выполненных тестов без failures/errors. Для свежих XML JVM-тесты запускаются с `--rerun-tasks`, а каждая connected-задача — с `--rerun`. Coverage task должна завершаться ненулевым кодом при нарушении порогов.

Формат записи команды `{"group":"unit","argv":["gradlew",":feature:library:testProdDebugUnitTest"]}` иллюстративный. Имя задачи проверяется в Gradle. Gate запускает платформенный Wrapper из `android/` и ищет JUnit-отчёты относительно этого же каталога. Команды передаются аргументами. Отчёт запуска сохраняется в `.local/quality/last-run.json` и содержит scope, коды завершения и статус для текущего запуска.

## Внедрение в D1–D3

Dev 1 настраивает варианты, toolchain и проверки D1-01. Dev 2 расширяет coverage и CI на бизнес-логику новых модулей. При добавлении группы проверяйте, что она падает на репрезентативном дефекте и проходит после его устранения. Владельцы модулей добавляют автоматизированные сценарии по своим задачам.

## Артефакты GitHub Actions

В успешном запуске **Repository checks** скачайте `dejaview-demoDebug-<sha>` или
`dejaview-prodDebug-<sha>`. Артефакт `android-quality-<sha>` содержит отчёт gate и
JUnit XML. В PR имя артефакта содержит SHA проверенной GitHub версии слияния.

Для локальной сборки тех же вариантов используйте Wrapper из корня репозитория.

```powershell
.\android\gradlew.bat -p android :app:assembleDemoDebug :app:assembleProdDebug
```

```bash
./android/gradlew -p android :app:assembleDemoDebug :app:assembleProdDebug
```

Для подписанной внутренней сборки владелец репозитория задаёт в окружении
`internal-release` переменную `DEJAVIEW_API_ORIGIN` и секреты
`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`
и `ANDROID_KEY_PASSWORD`. Затем запустите **Internal Android APK** на ветке
`main` и скачайте `dejaview-prodRelease-<sha>` с APK и контрольной суммой
SHA-256.
