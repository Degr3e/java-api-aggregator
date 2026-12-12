# Java API Aggregator

Консольная программа собирает температуру в Петербурге, онлайн Dota 2 и цену биткоина. За один запуск она опрашивает выбранные API по очереди и сохраняет результаты в JSON или CSV.

## Сборка и запуск

Нужен JDK 21 или новее. Gradle Wrapper входит в проект. При первом запуске нужен интернет для загрузки Gradle и библиотек. Все команды выполняются из корня проекта. На Windows вместо `./gradlew` используется `gradlew.bat`.

```bash
./gradlew clean build
./gradlew -q run --args="fetch weather,steam,crypto json create"
./gradlew -q run --args="fetch weather json append"
./gradlew -q run --args="read json"
./gradlew -q run --args="read json weather"
```

Если все API ответили, в файле будут четыре записи. Последняя команда покажет только два замера температуры.

Для CSV команды такие же.

```bash
./gradlew -q run --args="fetch steam,crypto csv create"
./gradlew -q run --args="fetch weather csv append"
./gradlew -q run --args="read csv"
./gradlew -q run --args="read csv steam"
```

## Команды

- `fetch <источники> <формат> <режим>` опрашивает источники в указанном порядке. Имена пишутся через запятую без пробелов.
- `read <формат> [источник]` читает файл без запросов к API. Если указать одно имя, программа покажет только записи этого источника.

Формат `json` выбирает файл `data/results.json`, формат `csv` — `data/results.csv`. Режим `create` создаёт файл или заменяет его содержимое. Режим `append` добавляет новые записи к старым. Если файла ещё нет, он создаётся. При дозаписи программа читает старый файл и сохраняет общий список через временный файл. Так в JSON остаётся один массив, а в CSV — один заголовок.

## Источники

| Имя | Запрос | Что берём из ответа |
|---|---|---|
| `weather` | [Open-Meteo](https://api.open-meteo.com/v1/forecast?latitude=59.94&longitude=30.31&current=temperature_2m) | Температура воздуха в °C из `current.temperature_2m` для координат Санкт-Петербурга |
| `steam` | [Steam Charts](https://api.steampowered.com/ISteamChartsService/GetGamesByConcurrentPlayers/v1/?format=json) | В массиве `response.ranks` ищем Dota 2 по `appid = 570` и берём `concurrent_in_game` из последнего обновления рейтинга |
| `crypto` | [Kraken](https://api.kraken.com/0/public/Ticker?pair=XBTUSD) | Цена последней сделки с биткоином в долларах из `result.XXBTZUSD.c[0]` |

Каждый источник возвращает одну запись `Measurement`. В ней есть имя источника, название, число, единица измерения и время получения ответа в UTC. Пример строки CSV с заголовком:

```csv
source,name,value,unit,fetchedAt
weather,Saint Petersburg,-3.7,°C,2026-12-12T22:10:14Z
```

## Как работает программа

`Main` создаёт объекты и передаёт зависимости через конструкторы. `Console` разбирает команду. Для сбора данных `Aggregator` проверяет список имён и по очереди вызывает `fetch()` у каждого `Source`. Запрос отправляет `ApiClient`, а класс источника разбирает ответ. Чтобы добавить источник, нужно реализовать `Source` и зарегистрировать объект в `Main`.

Таймаут подключения — 5 секунд, таймаут запроса — 15 секунд. При ошибке одного API программа пишет предупреждение и продолжает опрос. Если все запросы завершились ошибкой, старый файл сохраняется. При прерывании потока опрос останавливается.

## Тесты

```bash
./gradlew test
```

Тесты подставляют ответы через Mockito без запросов в сеть. Они проверяют разбор данных, ошибки опроса, чтение, замену и дозапись файлов. Отчёт Gradle находится в `build/reports/tests/test/index.html`.
