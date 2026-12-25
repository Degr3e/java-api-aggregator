# Java API Aggregator

Spring Boot приложение периодически и параллельно опрашивает три открытых API, приводит ответы к одной модели `Measurement` и сохраняет их в JSON или CSV. Опросом управляют через REST API.

Консольный режим первого этапа находится в ветке `main`.

## Сборка, запуск, тесты

Нужен JDK 21. При первом запуске нужен интернет, чтобы скачать Gradle и библиотеки. На Windows вместо `./gradlew` используется `gradlew.bat`.

```bash
./gradlew clean build   # сборка, тесты и проверка покрытия
./gradlew run           # запуск на http://localhost:8080
./gradlew test          # только тесты
```

Отчёт о покрытии: `build/reports/jacoco/test/html/index.html`. Если покрыто меньше 70% строк, `build` завершается ошибкой.

## Источники

| Имя | API | Параметры |
|---|---|---|
| `weather` | [Open-Meteo](https://open-meteo.com/): температура воздуха | `latitude`, `longitude` |
| `earthquake` | [USGS](https://earthquake.usgs.gov/fdsnws/event/1/): последнее землетрясение | `minmagnitude` |
| `crypto` | [Kraken](https://docs.kraken.com/): цена последней сделки | `pair` |

## Настройки

Значения по умолчанию лежат в `src/main/resources/application.yml`: `n`, `t`, формат, режим записи, путь к файлу и наборы параметров для каждого источника.

## Эндпоинты

| Запрос | Что делает |
|---|---|
| `POST /polling/start` | Запускает опрос |
| `POST /polling/stop` | Останавливает опрос и ждёт начатые запросы |
| `GET /polling/status` | Запущен ли опрос, источники, `n`, `t` |
| `GET /data` | Содержимое файла, можно добавить `?source=crypto` |

```bash
curl -X POST http://localhost:8080/polling/start
```

```bash
curl -X POST http://localhost:8080/polling/start -H "Content-Type: application/json" -d '{"n":2,"t":15,"format":"csv","mode":"create","sources":["crypto","weather"],"params":{"crypto":[{"pair":"SOLUSD"}]}}'
```

```bash
curl http://localhost:8080/polling/status
```

```bash
curl "http://localhost:8080/data?source=crypto"
```

```bash
curl -X POST http://localhost:8080/polling/stop
```

Все поля тела `/polling/start` необязательные. `sources` выбирает источники. Список в `params` полностью заменяет наборы из `application.yml` для этого источника. `mode`: `create` очищает файл при запуске, `append` дописывает в старый.

Если `t` больше 0, одинаковые задачи (тот же источник и те же параметры) объединяются в одну. При `t` = 0 опрос идёт без паузы, а одинаковые задачи выполняются отдельно.

Неверные параметры дают код 400, повторный запуск уже работающего опроса даёт 409.

## Как устроено

```
PollingController -> PollingService -> PollingScheduler (потоки)
                           |
                           +-> Aggregator -> Source -> ApiClient -> внешний API
                           +-> DataService -> FileStorage (JSON / CSV) -> файл
```

- `AppConfig` создаёт все объекты и передаёт зависимости через конструкторы.
- Задача = источник и набор параметров. Планировщик использует `ScheduledThreadPoolExecutor` из `n` потоков и `scheduleWithFixedDelay`: следующий опрос задачи начинается не раньше чем через `t` секунд после конца предыдущего.
- Методы `DataService` объявлены `synchronized`, поэтому в файл одновременно пишет только один поток.
- При закрытии приложения Spring вызывает `PollingService.stop()`, а затем `shutdown()` пула.
- Начало и конец каждого опроса пишутся в `logs/polling.log`.

Новый источник: создать класс с интерфейсом `Source`, добавить его в список в `AppConfig` и наборы параметров в `application.yml`.
