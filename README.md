# Автосервіс (autoservice)

Навчальний консольний проєкт «Автосервіс» для практичних робіт ПР2 і ПР3.
Підтримується Java 21, Maven, Google Guice 7 і локальний SQLite.

## Збірка і перевірки

```sh
mvn clean package
mvn test
mvn -q exec:java -Dexec.mainClass=ua.autoservice.Main
```

Повторний запуск виконується тією самою Maven-командою без `mvn clean`.

## Локальні артефакти

- `target/autoservice.db` — локальна база SQLite.
- `target/autoservice.html` — статична HTML-сторінка, прочитана через `IWorkOrderRepository`.
- `target/surefire-reports/` — звіти JUnit і Maven Surefire.

Каталог `target/` ігнорувався Git; `pom.xml` налаштовує `exec.mainClass=ua.autoservice.Main`.

## Архітектура

`WorkOrder` отримує `IWorkOrderRepository` через Constructor Injection у Google Guice.
SQL і JDBC містяться лише в `SqliteWorkOrderRepository`; модуль `AutoServiceModule`
надає з’єднання `jdbc:sqlite:target/autoservice.db`.

## UML-діаграми

- [Діаграма варіантів використання](docs/usecase.puml)
- [Діаграма класів](docs/class.mmd)
- [Діаграма послідовності](docs/sequence.mmd)
- [Діаграма станів](docs/state.mmd)
- [CRC-картки](docs/crc.md)
- [Попередній CRC XLSX](docs/crc.xlsx)
