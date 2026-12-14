# Implementation Plan: Перенесення Java-проєкту на Python

**Branch**: `individual` | **Date**: 2026-12-14 | **Spec**: [специфікація 005](spec.md)

**Input**: Feature specification from `/specs/005-python-migration/spec.md`

## Summary

Перенести застосунок «Автосервіс» із Java в локальну Python-реалізацію без зміни предметної поведінки ПР2–ПР4. Еталоном залишаються незмінні копії Java-коду в `legacy-java/`, а результат має зберігати MVC, DIP, Constructor Injection, усі 13 станів замовлення, схему SQLite, чотири HTTP-маршрути та українські повідомлення.

Python-план передбачає мінімальний одномодульний пакет з предметною моделлю, контролером, виглядом і єдиним FastAPI-адаптером. Зовнішні залежності обмежені uv, FastAPI та pytest; доступ до SQLite здійснюється вбудованим `sqlite3` через явну передачу з’єднання репозиторію.

## Technical Context

**Language/Version**: Python 3.11+ з керуванням через uv

**Primary Dependencies**: FastAPI, pytest

**Storage**: Локальний SQLite-файл `data/autoservice.db`; вбудований модуль `sqlite3`

**Testing**: pytest з фікстурами та тимчасовими ізольованими базами

**Target Platform**: Локальний ASGI-сервер Linux; HTTP-порт 8080

**Project Type**: Одномодульний локальний вебзастосунок за MVC

**Performance Goals**: Невеликий локальний список робіт; кожна типова CRUD-операція має завершуватися менше ніж за 200 мс у локальному Linux-середовищі. Критерій перевірки: медіана 100 вимірювань на тимчасовій SQLite-базі для GET/POST/PUT/DELETE не перевищує 200 мс.

**Constraints**: Без зовнішньої БД або контейнерів; робоча база не змінюється тестами; несумісна схема не мігрується автоматично

**Scale/Scope**: Одне замовлення `WO-DEMO`, чотири маршрути, одна статична сторінка і повна матриця 13 станів

## Constitution Check

*GATE: має пройти до Phase 0 дослідження та повторно перевіритися після Phase 1.*

- I. Мінімальна складність: лише наявні предметні класи, тонкий MVC-HTTP-шар і єдиний репозиторій.
- II. Єдина відповідальність: SQL лише в репозиторію; предметні правила не потрапляють у контролер чи вигляд.
- III. Вебзастосунок: консольні сценарії замінено FastAPI і статичною сторінкою.
- IV. Python/uv: застосунок запускається через uv, сервер слухає порт 8080.
- V. DIP/Constructor Injection: предметна модель залежить від протоколу репозиторію; з’єднання передається явно.
- VI. Назви Python-програмних елементів англійські, пояснення та користувацькі повідомлення українські.
- VII. Текстові UML-файли оновлюються синхронно.
- VIII. Специфікація, план і супровідні артефакти ведуться українською.
- IX. sqlite3 та еталонна схема; без seed-записів і автоматичних міграцій несумісної схеми.
- X. FastAPI залежність зосереджена в одному інфраструктурному адаптері; вигляд і модель не залежать від FastAPI.

**Gate до дослідження**: PASS.

## Project Structure

### Documentation (this feature)

```text
specs/005-python-migration/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── behavior-mapping.md
├── spec.md
├── specify-prompt.md
├── checklists/
│   └── requirements.md
└── contracts/
    └── autoservice-api.md
```

`tasks.md` створюється окремою наступною фазою `/speckit-tasks`, а не в цьому плані.

### Source Code (repository root)

```text
pyproject.toml
app/
├── __init__.py
├── main.py
├── model/
│   ├── __init__.py
│   ├── repair_task.py
│   ├── work_order.py
│   ├── work_order_status.py
│   ├── operation_result.py
│   └── work_order_repository.py
│   ├── spare_part.py
│   └── estimate.py
├── controller/
│   ├── __init__.py
│   └── auto_service_controller.py
├── view/
│   ├── __init__.py
│   └── auto_service_web_view.py
├── infrastructure/
│   ├── __init__.py
│   ├── sqlite_work_order_repository.py
│   ├── web_server.py
│   └── fastapi_web_server.py
├── static/
│   ├── index.html
│   ├── script.js
│   └── style.css
└── main.py

data/
└── autoservice.db

tests/
├── unit/
│   ├── test_repair_task.py
│   ├── test_spare_part_estimate.py
│   ├── test_architecture.py
│   ├── test_legacy_java_archive.py
│   ├── test_behavior_mapping.py
│   └── test_state_transitions.py
├── model/
│   └── test_work_order_operations.py
├── repository/
│   └── test_sqlite_repository.py
├── contract/
│   └── test_http_contract.py
├── performance/
│   └── test_crud_latency.py
└── conftest.py
```

**Structure Decision**: натуральна Python-структура етапів застосунку з явними пакетами `model`, `controller`, `view`, `infrastructure`. Репозиторій і FastAPI-сервер мають окремі модулі відповідно до SRP. Точка запуску в `app/main.py` явною передачей створює з’єднання, репозиторій, модель, вигляд, контролер і вебсервер.

## Implementation Phases

### Phase 0 — Архітектурне дослідження

Зафіксувати рішення щодо:
- сумісності схеми й роботи зі старою базою;
- точної нормалізації `Decimal`;
- явного композиційного складу залежностей;
- HTTP-адаптера FastAPI та статичних файлів;
- ізольованих тестових SQLite-баз;
- оновлення README та п’яти текстових UML/CRC-файлів.

Відповіді й альтернативи будуть у `research.md`.

### Phase 1 — Модель даних і контракти

Описати сутності `RepairTask`, `WorkOrder`, `WorkOrderStatus`, `OperationResult` і протокол `WorkOrderRepository` у `data-model.md`.

Закріпити JSON-формат і коди чотирьох маршрутів у `contracts/autoservice-api.md`.

Створити `quickstart.md` для uv-запуску, pytest-перевірок, HTTP-сценаріїв і перезапуску.

Створити `behavior-mapping.md`, який зіставляє Java-класи/сценарії, Python-артефакти й автоматизовані перевірки.

### Phase 2 — Реалізація

Не входить до `/speckit-plan`. Реалізація та створення `tasks.md` виконуються окремою фазою `/speckit-tasks` та `/speckit-implement`.

## Gate Re-check after Phase 1

- Модель не містить HTTP і SQL.
- Контролер не містить предметних правил і SQL.
- Вигляд не містить предметних правил і не залежить від FastAPI.
- Усі SQL-запити й створення з’єднання обмежені репозиторієм та точкою запуску.
- Чотири маршрути мають відповідний HTTP-контракт.
- Повна матриця 13 станів і атомарність SQLite закріплені в тестовому плані.
- План передбачає тільки оновлення п’яти перелічених UML/CRC-файлів і README; `crc.xlsx` та `usecase.puml` залишаються незмінними.

**Gate після Phase 1**: PASS.

## Complexity Tracking

Порушень конституції немає. Таблиця винятків не потрібна.
