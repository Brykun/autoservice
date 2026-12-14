# Автосервіс (autoservice)

Локальний вебзастосунок «Автосервіс» за архітектурою MVC для практичних робіт ПР2–ПР3.
Підтримуються Java 21, Maven, Google Guice 7, Javalin 6, Jackson і локальний SQLite.

## Збірка і перевірки

```sh
mvn clean package
mvn test
mvn exec:java
```

Повторний запуск виконується тією самою Maven-командою без `mvn clean`.

## Локальні артефакти

- `target/autoservice.db` — локальна база SQLite.
- Вебсторінка доступна на `http://localhost:8080/`.
- `target/surefire-reports/` — звіти JUnit і Maven Surefire.

Каталог `target/` ігнорувався Git; `pom.xml` налаштовує `exec.mainClass=ua.autoservice.Main`.

## Архітектура

`WorkOrder` отримує `IWorkOrderRepository` через Constructor Injection у Google Guice.
SQL і JDBC містяться лише в `SqliteWorkOrderRepository`; модуль `AutoServiceModule`
надає з’єднання `jdbc:sqlite:target/autoservice.db`.

## MVC-вебінтерфейс

- `Main` запускає `JavalinWebServer` на порту 8080.
- `AutoServiceController` координує предметні наміри і не знає Javalin чи SQL.
- `AutoServiceWebView` перетворює предметні `OperationResult` на JSON і HTTP `200/201/400/404/409`.
- Статичні файли знаходяться в `src/main/resources/public/`.

Маршрути:

| Метод | Маршрут | Успіх |
|---|---|---|
| GET | `/api/autoservice` | 200 |
| POST | `/api/autoservice` | 201 |
| PUT | `/api/autoservice/{id}` | 200 |
| DELETE | `/api/autoservice/{id}` | 200 |

## UML-діаграми

- [Діаграма варіантів використання](docs/usecase.puml)
- [Діаграма класів](docs/class.mmd)
- [Діаграма послідовності](docs/sequence.mmd)
- [Діаграма станів](docs/state.mmd)
- [CRC-картки](docs/crc.md)
- [Попередній CRC XLSX](docs/crc.xlsx)
