# Implementation Plan: Вебінтерфейс автосервісу за MVC

**Branch**: `mvc` | **Date**: 2026-12-14 | **Spec**: [специфікація 004](spec.md)

**Input**: Feature specification from `/specs/004-autoservice-mvc-web/spec.md`

## Summary

Доповнити наявний застосунок «Автосервіс» локальним вебінтерфейсом керування ремонтними роботами без зміни предметної моделі ПР2–ПР3 та SQLite-схеми ПР3. Реалізація збережe `WorkOrder`, `RepairTask`, правила станів і `SqliteWorkOrderRepository`, додасть тонкі `AutoServiceController`, `AutoServiceWebView`, `WebServer`/`JavalinWebServer`, статичну сторінку та API-контракти для читання, додавання, редагування й видалення.

MVC-поділ: модель перевіряє предметні правила й повертає український `OperationResult` без HTTP; контролер створює доменні запити й викликає модель; вигляд перетворює результат на HTTP-статуси та спільну JSON-відповідь; лише `JavalinWebServer` знає Javalin/Jackson. Наявна SQLite-база відновлюється під час запуску, а повторні перезапуски не створюють демонстраційних робіт.

## Technical Context

**Language/Version**: Java 21, Maven

**Primary Dependencies**: Google Guice 7, Javalin 6, jackson-databind, slf4j-simple, SQLite JDBC, JUnit 5

**Storage**: Наявний локальний файл SQLite `target/autoservice.db`, таблиця `repair_tasks`

**Testing**: JUnit 5 через Maven Surefire, предметні та HTTP-контрактні перевірки

**Target Platform**: Локальний вебзастосунок для Linux/консольного запуску через Maven; HTTP на порту 8080

**Project Type**: Одномодульний Maven-вебзастосунок із серверним MVC

**Performance Goals**: Невеликі локальні списки ремонтних робіт; типова затримка локальної CRUD-операції менше 200 мс

**Constraints**: Без зовнішнього сервера БД і контейнерів; без консольних сценаріїв і `HtmlReportWriter`; статичні файли лише в `src/main/resources/public`

**Scale/Scope**: Одне замовлення `WO-DEMO`, одна таблиця робіт, чотири HTTP-маршрути, одна вебсторінка

## Constitution Check

*GATE: має пройти до Phase 0 дослідження та повторно перевіритися після Phase 1.*

- I. Мінімальна складність: лише чотири маршрути, простий DTO-відповідь і наявний репозиторій; жодних нових сервісів/таблиць.
- II. Єдина відповідальність: модель містить предметні правила; контролер координує; вигляд формує HTTP/JSON; сервер оголошує маршрути.
- III. Консоль замінено вебсторінкою: `Main` запускає сервер, а консольні демонстрації та `HtmlReportWriter` вилучаються.
- IV. Java 21/Maven: локальний Javalin-сервер слухає порт 8080.
- V. DIP/Constructor Injection: абстракції моделі та сервера прив’язуються в Guice.
- VI. Програмні елементи англійською, пояснення та користувацькі повідомлення українською.
- VII. UML у `docs` зберігається текстово й оновлюється для MVC.
- VIII. Специфікація й план ведуться українською.
- IX. SQL тільки в `SqliteWorkOrderRepository`; з’єднання SQLite передається через `@Provides`.
- X. Модель не знає HTTP; контролер не знає Javalin/SQL; вигляд не знає Javalin/предметних правил.

**Gate результат до дослідження**: PASS.

## Gate Re-check after Phase 1

Артефакти закріплюють один локальний MVC-застосунок без нових таблиць і сервісів.

- **Модель**: `WorkOrder`, `RepairTask`, `IWorkOrderRepository` лишаються предметними й не містять HTTP/SQL.
- **Вигляд**: єдина українська JSON-схема і явне перетворення моделі на HTTP-статуси.
- **Контролер**: координує дані запиту й передає намір моделі.
- **Інфраструктура**: Javalin/Jackson і JDBC обмежені відповідними реалізаціями.
- **Дані**: стабільний `taskId` не змінюється редагуванням і зберігається в наявній таблиці.
- **Складність**: чотири маршрути й три статичні файли; без фреймворків чи бібліотек CSS поза вимогами.

**Gate результат після Phase 1**: PASS.

## Project Structure

### Documentation (this feature)

```text
specs/004-autoservice-mvc-web/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── autoservice-api.md
└── tasks.md
```

`tasks.md` створюється окремою наступною фазою `/speckit-tasks`, а не в цьому плані.

### Source Code (repository root)

```text
src/main/java/ua/autoservice/
├── RepairTask.java
├── WorkOrder.java
├── WorkOrderStatus.java
├── IWorkOrderRepository.java
├── SqliteWorkOrderRepository.java
├── AutoServiceController.java
├── AutoServiceWebView.java
├── WebServer.java
├── JavalinWebServer.java
├── AutoServiceModule.java
└── Main.java

src/main/resources/public/
├── index.html
├── script.js
└── style.css

src/test/java/ua/autoservice/
├── WorkOrderRepositoryTests.java
├── StateTransitionTests.java
└── mvc/
    ├── ModelOperationTests.java
    ├── WebViewTests.java
    └── WebServerIntegrationTests.java
```

**Structure Decision**: зберегти наявний пакет предметної області `ua.autoservice` і мінімально доповнити його MVC-класами; окремі пакети для чотирьох шарів не потрібні. Концептуальне розмежування буде закріплено названими класами, залежностями й UML-блоками `model`, `view`, `controller`, `infrastructure`.

## Complexity Tracking

Порушень конституції немає. Таблиця винятків не потрібна.
