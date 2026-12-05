# Каталог Puppet Forge — персистентность и платформа (ЛР5)

Каталог загружает модули из API Puppet Forge страницами. Просмотренные страницы,
избранное, язык и тема остаются доступны после перезапуска.

## Настройка

Адрес API в репозитории не хранится. Перед первой сборкой добавьте его в
`local.properties` (файл в `.gitignore`):

```properties
forge.baseUrl=<адрес API Puppet Forge, без /v3>
```

Вместо этого можно передать `-Pforge.baseUrl=…` или задать переменную окружения
`FORGE_BASE_URL`. При сборке задача `generateAppConfig` кладёт адрес в
сгенерированный `AppConfig` (каталог `build`, в git не попадает). Без адреса
сборка останавливается с понятным сообщением.

## Запуск

```bash
./gradlew :app:desktopApp:run                    # основной таргет, интерфейс на русском
./gradlew :app:desktopApp:run -Plocale=en        # английский при первом запуске
./gradlew :app:androidApp:assembleDebug          # Android
./gradlew :app:webApp:wasmJsBrowserDevelopmentRun  # wasm в браузере
./gradlew :app:shared:jvmTest                    # тесты API, разбора ответа и офлайна
python3 tools/check-strings.py                   # паритет ключей локалей
```

## Проверка ЛР5

| Проверка | Ожидаемый результат |
|---|---|
| Отметить модуль звездой, переключить тему и язык, перезапустить приложение | Модуль есть в «Избранном», тема и язык восстановлены. |
| Загрузить каталог и вторую страницу, отключить сеть, открыть приложение снова | Видны сохранённые страницы и пометка «Данные из кэша». Поиск по новым запросам проверяет загруженные модули. |
| Открыть модуль и менять ширину окна или ориентацию планшета | От 840 dp список и детали стоят рядом, в узком окне виден один экран. Выбранный модуль и поисковый запрос сохраняются при смене раскладки. |
| Открыть детали в браузере, скопировать адрес и открыть его в новой вкладке | Адрес содержит `#/modules/<slug>`. Кнопки браузера «Назад» и «Вперёд» меняют экран вместе с адресом. |
| Нажать кнопку экспорта в «Избранном» | Desktop сохраняет `puppet-forge-favorites.txt` в домашней папке. Android пишет его в каталог приложения, iOS в Documents. Веб передаёт файл браузеру для скачивания. |

Для перезагрузки веб-страницы без сети сначала откройте её онлайн через HTTPS
или localhost и дождитесь установки service worker. Он сохраняет оболочку и
ресурсы приложения. Каталог, избранное и настройки хранятся в `localStorage`,
отдельно для каждого origin. На desktop используется `~/.puppet-forge`, на
Android — `SharedPreferences`, на iOS — `NSUserDefaults`.

Строки и оба варианта звезды лежат в `composeResources`. В браузере эти
файлы загружаются отдельно, на desktop и Android они идут в пакете приложения.

## Устройство

```text
app/shared/src/commonMain/kotlin/com/example/puppet/
  Screen.kt              маршруты: sealed interface Screen { List, Detail(slug) }
  App.kt                 тема, шапка, навигация
  AppGraph.kt            зависимости (ViewModel): закрывает репозиторий и HTTP-клиент
  domain/                PuppetModule, ModulesPage, ModuleRepository, соседи
  data/network/          ForgeApi (запросы) и expect platformHttpClient
  data/dto/              модели ответа API (kotlinx.serialization)
  data/                  ForgeParser, ModuleRepositoryImpl, CatalogCache, FavoritesStore
  store/                 контракт строкового хранилища и expect-фабрика
  ui/navigation/         Navigator (бэкстек) и AppNavDisplay (NavDisplay)
  ui/model/              UI-модели и мапперы
  ui/components/         AppScaffold, CardSurface, ModuleAvatar, LoadError
  ui/screens/list/       состояние, намерения, ViewModel, фабрика, экран
  ui/screens/detail/     то же для детали
app/shared/src/{android,jvm,ios,js,wasmJs}Main/.../data/network/
  PlatformHttpClient.*.kt  actual: движок OkHttp, Darwin или Js
```

- Сеть — Ktor Client. Движок у каждой платформы свой и выбирается через
  `expect`/`actual`: OkHttp на Android и JVM, Darwin на iOS, Js (fetch) в браузере.
- Асинхронность — корутины во `viewModelScope`. Отмена (новый поисковый запрос,
  уход с экрана) пробрасывается как `CancellationException` и ошибкой не считается.
- Разбор ответа — `kotlinx.serialization`. Модели ответа (`data/dto`) отделены от
  доменных и от UI-моделей, неизвестные поля игнорируются.
  `ContentNegotiation` читает тело ответа в `JsonElement`, затем `ForgeParser`
  преобразует его в DTO и доменные модели. Клиент и парсер получают общий `Json` извне.
- Разбор JSON, перевод в UI-модели и склейка страниц выполняются на
  `Dispatchers.Default`, а не на UI-диспетчере.
- Успешные ответы попадают в ограниченный локальный кэш. При ошибке запроса
  репозиторий использует сохранённый ответ. Битый JSON считается пустым кэшем.
  Полные карточки избранного хранятся отдельным ключом и доступны при потере кэша.
- Соседи модуля — соседние места в рейтинге всего каталога по загрузкам. Если модуль
  есть в уже загруженном начале списка, они берутся оттуда без запросов; иначе позиция
  находится двоичным поиском по смещению (около 13 запросов по одной записи) и окно
  вокруг неё берётся одним запросом. Соседи грузятся отдельно от карточки модуля.
- HTTP-клиент принадлежит репозиторию, а репозиторий — `AppGraph` (ViewModel):
  при очистке хранилища ViewModel он закрывается.
- Навигация — Navigation 3, мультиплатформенная сборка JetBrains
  `org.jetbrains.androidx.navigation3:navigation3-ui`. Заданы прямой переход,
  возврат и предиктивный возврат. Адаптивная сцена Navigation 3 использует ширину окна.
- Экраны — MVI: вниз состояние (`StateFlow` из ViewModel), вверх намерения
  (`onIntent`). ViewModel в экран не передаётся. Состояния помечены `@Immutable`.
- Подписи — только в `composeResources`: `values` (русский) и `values-en`.
- Тема — токены `MaterialTheme`, светлая и тёмная, переключатель в шапке.
- Отчёт компилятора Compose пишется в `app/shared/build/compose_compiler`.
