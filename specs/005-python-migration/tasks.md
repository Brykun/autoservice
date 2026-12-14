# Tasks: Перенесення Java-проєкту на Python

**Input**: Design documents from `/specs/005-python-migration/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/, quickstart.md

**Tests**: Тести обов'язкові за FR-015 і success criteria: предметні, MVC/DIP, HTTP, SQLite, перезапуск.

**Organization**: Завдання згруповано за п'ятьма історіями користувача для незалежної реалізації та перевірки.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Завдання може виконуватися паралельно з іншими завданнями в одному блоці, без спільних незавершених залежностей.
- **[Story]**: [US1]–[US5] належать до відповідної користувацької історії.
- Кожне завдання містить точний шлях файлу.

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Створити базове Python-середовище та перевірити вихідний Java-еталон.

- [X] T001 Створити структуру пакетів `app/`, `app/model/`, `app/controller/`, `app/view/`, `app/infrastructure/`, `app/static/`, `tests/`, `tests/unit/`, `tests/model/`, `tests/repository/`, `tests/contract/` і `data/`.
- [X] T002 Створити `pyproject.toml` з Python 3.11+, uv-конфігурацією, FastAPI та pytest як дозволеними залежностями.
- [X] T003 Створити `uv.lock` через `uv sync` і зафіксувати відтворюване середовище проєкту.
- [X] T004 Додати порожні `__init__.py` у пакети `app/model/`, `app/controller/`, `app/view/` і `app/infrastructure/`.
- [X] T005 Перевірити поточну гілку `individual`, що `legacy-java/src/` і `legacy-java/pom.xml` містять незмінні копії Java-еталону ПР2-ПР4 і що зміни належать задачі 005.
- [X] T006 Перевірити контрольні хеші або зміни Git для `legacy-java/src/` і `legacy-java/pom.xml`, не змінюючи вихідні файли.
- [X] T007 Перенести у `app/static/index.html`, `app/static/script.js` і `app/static/style.css` статичний вміст Java-копії байт-на-байт і перевірити SHA-256 порівняно з `legacy-java/src/main/resources/public/` без предметної логіки в JavaScript.
- [X] T008 Створити спільну pytest-фікстуру тимчасових SQLite-баз у `tests/conftest.py`, яка забороняє читання або зміну `data/autoservice.db`.

**Checkpoint**: Структура проєкту готова, Java-еталон заархівований, Python-залежності визначені.

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Реалізувати спільні предметні протоколи й схему, які блокують усі користувацькі історії.

**⚠️ CRITICAL**: Жодна фаза користувацької історії не починається до завершення цієї фази.

- [X] T009 Створити enum `ApprovalStatus` із PENDING, APPROVED, REJECTED, DEADLINE_EXPIRED у `app/model/repair_task.py`.
- [X] T010 Створити модель `RepairTask` із стабільним `task_id`, точним `Decimal`, `additional`, `approval_status` і `completed` у `app/model/repair_task.py`.
- [X] T011 Створити повний enum `WorkOrderStatus` із рівно 13 станів у `app/model/work_order_status.py`.
- [X] T012 Створити предметний тип `OperationResult` і статуси SUCCESS_CREATED, SUCCESS, INVALID, NOT_FOUND, CONFLICT у `app/model/operation_result.py`.
- [X] T013 Створити протокол `WorkOrderRepository` із `find_by_id`, `find_all` і `save` у `app/model/work_order_repository.py`.
- [X] T014 Створити базову модель `WorkOrder` з `WO-DEMO`, `ESTIMATE_PREPARED`, порожньою колекцією й репозиторієм через конструктор у `app/model/work_order.py`.
- [X] T015 Реалізувати в `app/model/work_order.py` повну матрицю переходів і предметні відмови 13 станів без HTTP-кодів і SQL.
- [X] T016 Реалізувати в `app/model/work_order.py` атомарні CRUD-операції, перевірку ключа, редагування лише опису і ціни та заборону завершених робіт.
- [X] T017 Реалізувати перевірку сумісності еталонних таблиць і колонок для `work_orders`, `repair_tasks`, `spare_parts` у `app/infrastructure/sqlite_work_order_repository.py`.
- [X] T018 Створити протоколи `WebServer` та транспортно-незалежний contract для FastAPI-адаптера у `app/infrastructure/web_server.py`.

**Checkpoint**: Блокуюча предметна модель, протоколи DIP і правила сумісності схеми готові.

## Phase 3: User Story 1 - Підготовка еталонного перенесення (Priority: P1) 🎯 MVP

**Goal**: Зафіксувати незмінний Java-еталон і перевірити належність усіх артефактів задачі 005.

**Independent Test**: Перевірити гілку `individual`, відсутність змін в `legacy-java/src/` і `legacy-java/pom.xml`, а також повноту звітної таблиці відповідності.

### Tests for User Story 1

- [X] T019 [P] [US1] Додати перевірку незмінності контрольних файлів Java-еталону в `tests/unit/test_legacy_java_archive.py`.
- [X] T020 [P] [US1] Додати перевірку повноти і посилань таблиці відповідності у `tests/unit/test_behavior_mapping.py`.

### Implementation for User Story 1

- [X] T021 [US1] Узгодити шляхи і назви еталонних Java-класів у `specs/005-python-migration/behavior-mapping.md`.
- [X] T022 [US1] Оновити `specs/005-python-migration/behavior-mapping.md` способами перевірки Python для кожного PР2-PР4-сценарію.
- [X] T023 [US1] Зафіксувати в `specs/005-python-migration/behavior-mapping.md`, що внутрішня структура Java не копіюється механічно.
- [X] T024 [US1] Перевірити незмінність специфікацій 001-004 і повний файл промпту `specs/005-python-migration/specify-prompt.md`.

**Checkpoint**: User Story 1 перевірена як незалежний інваріант перенесення.

## Phase 4: User Story 2 - Повторення предметної поведінки (Priority: P1)

**Goal**: Повторити предметну поведінку ПР2-ПР4 у Python-моделі без HTTP і SQL-залежностей.

**Independent Test**: Запустити предметні й state-transition-тести з підставним репозиторієм і тимчасовою колекцією.

### Tests for User Story 2

- [X] T025 [P] [US2] Створити unit-тести `RepairTask`, `SparePart`, `Estimate`, Decimal scale 2, HALF_UP і генерації стабільного `task_id` у `tests/unit/test_repair_task.py` та `tests/unit/test_spare_part_estimate.py`.
- [X] T026 [P] [US2] Створити параметризовану 13×13 pytest-матрицю дозволених і заборонених переходів у `tests/unit/test_state_transitions.py`.
- [X] T027 [P] [US2] Створити тест підставного репозиторію і DIP-впровадження без реального SQLite у `tests/model/test_work_order_operations.py`.
- [X] T028 [P] [US2] Створити тести створення, редагування, видалення, невідомого `taskId` та завершеної роботи у `tests/model/test_work_order_operations.py`.
- [X] T029 [P] [US2] Створити тест відсутності часткових змін моделі після предметної відмови, точності кошторису, публічних правил `SparePart` і завершених робіт у `tests/model/test_work_order_operations.py`.

### Implementation for User Story 2

- [X] T030 [US2] Реалізувати нормалізацію опису, точного `Decimal` і нових `RT-*` ідентифікаторів у `app/model/repair_task.py`.
- [X] T031 [US2] Реалізувати повні предметні переходи з Java-матриці та предметну композицію `RepairTask`, `SparePart`, `Estimate` в `app/model/work_order_status.py`, `app/model/spare_part.py`, `app/model/estimate.py` і `app/model/work_order.py`.
- [X] T032 [US2] Реалізувати предметні методи list/create/update/delete в `app/model/work_order.py` із `OperationResult` без HTTP-кодів.
- [X] T033 [US2] Реалізувати предметний маршрут додаткової роботи `propose_additional_task` у `app/model/work_order.py`.
- [X] T034 [US2] Забезпечити редагування лише description і price та заборону редагування й видалення завершених робіт у `app/model/work_order.py`.
- [X] T035 [US2] Забезпечити, що репозиторій передається через конструктор і не існує прихованого реєстру або предметного Singleton у `app/model/work_order.py`.
- [X] T036 [US2] Реалізувати українські предметні повідомлення успіху й відмови в `app/model/work_order.py` і `app/model/operation_result.py`.

**Checkpoint**: Незалежна предметна поведінка ПР2-ПР4 повністю перевірена підставним сховищем.

## Phase 5: User Story 3 - HTTP-сумісність і збереження даних (Priority: P1)

**Goal**: Надати чотири FastAPI-маршрути з еталонним JSON/HTTP-контрактом і атомарним SQLite-збереженням.

**Independent Test**: Виконати HTTP-тести чотирьох маршрутів на тимчасовій SQLite-базі, потім перевідкрити сховище і перевірити перезапуск.

### Tests for User Story 3

- [X] T037 [P] [US3] Створити HTTP-контрактні тест GET і порожньої БД у `tests/contract/test_http_contract.py`.
- [X] T038 [P] [US3] Створити HTTP-контрактний тест POST для успіху, 400 і 409 у `tests/contract/test_http_contract.py`.
- [X] T039 [P] [US3] Створити HTTP-контрактний тест PUT для 200, 400, 404 і 409 у `tests/contract/test_http_contract.py`.
- [X] T040 [P] [US3] Створити HTTP-контрактні тест DELETE для 200, 404 і 409 у `tests/contract/test_http_contract.py`.
- [X] T041 [P] [US3] Створити тести відмови невідомого `taskId`, українського повідомлення і відсутності змін у `tests/contract/test_http_contract.py`.
- [X] T042 [P] [US3] Створити ізольовані repository-тести схеми, CRUD, rollback, повної композиції `RepairTask`/`SparePart`/`Estimate` і перезапуску в `tests/repository/test_sqlite_repository.py`.

### Implementation for User Story 3

- [X] T043 [US3] Реалізувати тонкий `AutoServiceController` із створенням предметного запиту і передаванням до моделі у `app/controller/auto_service_controller.py`.
- [X] T044 [US3] Реалізувати незалежний від FastAPI `AutoServiceWebView`, який відображає `OperationResult` у 200/201/400/404/409 і JSON у `app/view/auto_service_web_view.py`.
- [X] T045 [US3] Реалізувати єдиний FastAPI-адаптер із маршрутами GET, POST, PUT і DELETE у `app/infrastructure/fastapi_web_server.py`.
- [X] T046 [US3] Реалізувати атомарний `SqliteWorkOrderRepository` з явним `sqlite3.Connection`, еталонною схемою й rollback у `app/infrastructure/sqlite_work_order_repository.py`.
- [X] T047 [US3] Реалізувати явний композиційний склад залежностей і запуск порту 8080 у `app/main.py`.
- [X] T048 [US3] Забезпечити в `app/infrastructure/fastapi_web_server.py` порожню базу без seed-записів і початкове замовлення `WO-DEMO`, `ESTIMATE_PREPARED`.
- [X] T049 [US3] Налаштувати статичну сторінку і маршрути FastAPI так, щоб предметні правила залишалися на сервері, а браузерний JS лише надсилав запити у `app/static/script.js`.
- [X] T050 [US3] Забезпечити точну нормалізацію ціни до scale 2 і рядкового формату після ROUND_HALF_UP у HTTP/модельному шарі.

**Checkpoint**: Усі чотири маршрути й репозиторій перевірені незалежно на тимчасових SQLite-базах.

## Phase 6: User Story 4 - Архітектура та перевірки якості (Priority: P2)

**Goal**: Довести MVC, DIP, SRP, ізоляцію тестів і повну відповідність Java/Python.

**Independent Test**: Запустити повний `uv run pytest`, перевірити межі шарів і переконатися, що робоча БД не змінена.

### Tests for User Story 4

- [X] T051 [P] [US4] Додати архітектурні тестові перевірки відсутності HTTP/SQL у моделі, відсутності предметних правил у контролері/вигляді та фактичної структури тестів у `tests/unit/test_architecture.py`.
- [X] T052 [P] [US4] Додати тест з підставним репозиторієм для явного Constructor Injection у `tests/model/test_work_order_operations.py`.
- [X] T053 [P] [US4] Додати тест ізоляції: pytest не читає й не змінює `data/autoservice.db` у `tests/conftest.py`.
- [X] T054 [P] [US4] Додати end-to-end pytest-перевірку перезапуску HTTP-сервера, відновлення всіх атрибутів і 100 вимірювань типової CRUD-операції у `tests/contract/test_http_contract.py` та `tests/performance/test_crud_latency.py`.

### Implementation for User Story 4

- [X] T055 [US4] Налаштувати повний pytest-набір у `pyproject.toml`, включно з unit, model, repository, contract і performance розділами та критерієм SC-008.
- [X] T056 [US4] Перевірити і усунути порушення MVC, DIP і SRP у пакетах `app/model/`, `app/controller/`, `app/view/` і `app/infrastructure/`.
- [X] T057 [US4] Створити smoke-команду запуску через uv і перевірити адресу `http://localhost:8080/` у `specs/005-python-migration/quickstart.md`.
- [X] T058 [US4] Додати перевірку несумісної SQLite-схеми як помилки запуску або явної відмови без автоматичної міграції в `app/infrastructure/sqlite_work_order_repository.py`.

**Checkpoint**: Архітектурні межі, DIP і повний pytest-набір ізольовані від робочої БД.

## Phase 7: User Story 5 - Оновлення документації й діаграм (Priority: P2)

**Goal**: Синхронізувати README, UML і CRC із Python-реалізацією, зберігши зовнішні артефакти без змін.

**Independent Test**: Порівняти назви Python-класів у README і п'яти текстових UML/CRC-файлах із фактичними пакетами; перевірити, що `crc.xlsx` і `usecase.puml` не змінені.

### Implementation for User Story 5

- [X] T059 [P] [US5] Оновити `README.md` інструкціями Python 3.11+, uv, pytest, FastAPI, портом 8080 і локальною SQLite-БД.
- [X] T060 [P] [US5] Оновити `docs/class.mmd` для Python-пакетів model, controller, view і infrastructure і протоколів DIP.
- [X] T061 [P] [US5] Оновити `docs/sequence.mmd` сценаріями читання і зміни від браузера через FastAPI, MVC-шари і SQLite.
- [X] T062 [P] [US5] Оновити `docs/state.mmd` рівно 13 Python-станами і всіма дозволеними предметними переходами.
- [X] T063 [P] [US5] Оновити `docs/crc.md` Python-класами, обов'язками й співвиконавцями відповідно до розподілу SRP/DIP.
- [X] T064 [P] [US5] Оновити `docs/component.puml` компонентами model, controller, view, infrastructure, FastAPI, SQLite та actor користувача.
- [X] T065 [US5] Перевірити узгодженість Python-імен і маршрутів у `README.md`, `docs/class.mmd`, `docs/sequence.mmd`, `docs/state.mmd`, `docs/crc.md` і `docs/component.puml`.
- [X] T066 [US5] Оновити `specs/005-python-migration/quickstart.md` фінальними uv-командами запуску, pytest і HTTP-перевірок.
- [X] T067 [US5] Перевірити, що `docs/crc.xlsx` і `docs/usecase.puml` залишилися без змін у Git diff.

**Checkpoint**: Документація узгоджена з Python-реалізацією, а заборонені артефакти не змінені.

## Phase 8: Polish & Cross-Cutting Concerns

**Purpose**: Провести фінальну перевірку вимог, технологічних меж і готовності перенесення.

- [X] T068 [P] Виконати `uv sync --locked` і переконатися, що застосунок запускається через uv на порту 8080.
- [X] T069 [P] Виконати повний `uv run pytest`, включно з `tests/performance/test_crud_latency.py`, і зафіксувати покриття предметної матриці, SparePart/Estimate, HTTP, SQLite, перезапуску та медіани SC-008.
- [X] T070 [P] Перевірити поточну гілку `individual`, Git diff усіх змін, SHA-256 статичних файлів проти Java-еталону та відсутність змін у `legacy-java/`, специфікаціях 001-004, `docs/crc.xlsx` і `docs/usecase.puml`.
- [X] T071 Перевірити у `specs/005-python-migration/checklists/requirements.md`, що обидва раніше невиконані пункти мають явне обґрунтування і узгоджену технологічну формулювання.
- [X] T072 Перевірити у `specs/005-python-migration/spec.md`, що всі FR і SC мають відповідне завдання та спосіб перевірки.
- [X] T073 Перевірити відсутність seed-записів у новій БД і початковий стан нового замовлення у `data/autoservice.db`.
- [X] T074 Перевірити повний контракт відповіді й чотирьох маршрутів проти `specs/005-python-migration/contracts/autoservice-api.md`.
- [X] T075 Перевірити, що повний цикл не змінює робочу SQLite-БД і що всі repository-тести використовують тимчасові бази.

**Checkpoint**: Повний перенос готовий до перевірки і фінального ревью.

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: Немає залежностей; може початися одразу.
- **Foundational (Phase 2)**: Залежить від завершення Setup і блокує всі користувацькі історії.
- **User Story 1 (Phase 3)**: Залежить від Phase 2 та перевіряє незмінність еталону.
- **User Story 2 (Phase 4)**: Залежить від Phase 2; є необхідною предметною основою для US3.
- **User Story 3 (Phase 5)**: Залежить від US2 і Phase 2; зв'язує предметну модель із FastAPI і SQLite.
- **User Story 4 (Phase 6)**: Залежить від US2 і US3 для повного архітектурного й інтеграційного набору перевірок.
- **User Story 5 (Phase 7)**: Залежить від stabilised артефактів US2-US4, але документаційні оновлення окремих файлів можуть виконуватися паралельно.
- **Polish (Phase 8)**: Залежить від усіх запланованих користувацьких історій.

### User Story Dependencies

- **US1 (P1)**: Незалежна; перевіряє еталонне архівування.
- **US2 (P1)**: Незалежна предметна MVP-фаза після Foundation.
- **US3 (P1)**: Інтегрує US2 з HTTP і SQLite; без US2 не може бути повністю перевірена.
- **US4 (P2)**: Перевіряє US2/US3 через DIP, MVC і повний pytest-набір.
- **US5 (P2)**: Фінальна синхронізація документації з усіма реалізованими користувацькими історіями.

### Within Each User Story

- Тести пишуться перед відповідною реалізацією і мають спочатку падати.
- Моделі перед репозиторіями і сервісами.
- Контролер перед FastAPI-реєстрацією маршрутів.
- Вигляд окремо від FastAPI і предметних правил.
- Реалізація історії завершується перед переходом до наступної.

## Parallel Opportunities

- У Setup завдання T005-T007 можуть виконуватися паралельно після створення структури T001-T004.
- У Foundation протоколи і моделі T009-T014 можуть бути розділені за різними файлами, але T015-T016 залежать від T014.
- У US2 тестові файли T025-T029 і файлові реалізації T030-T031 можуть виконуватися паралельно лише після узгодження сигнатур.
- У US3 HTTP-тести T037-T042 та окремі implementation-файли T043-T046 мають різні власники й можуть розподілятися паралельно.
- У US5 усі п'ять UML/README-оновлень T059-T064 можна виконувати паралельно після US2-US4.

## Parallel Example: User Story 2

```text
T025 tests/unit/test_repair_task.py
T026 tests/unit/test_state_transitions.py
T027 tests/model/test_work_order_operations.py
T030 app/model/repair_task.py
T031 app/model/work_order_status.py
```

## Parallel Example: User Story 3

```text
T037-T042 tests/contract/ і tests/repository/
T043 app/controller/auto_service_controller.py
T044 app/view/auto_service_web_view.py
T045 app/infrastructure/fastapi_web_server.py
T046 app/infrastructure/sqlite_work_order_repository.py
```

## Implementation Strategy

### MVP First (US1 + US2)

1. Завершити Phase 1: Setup.
2. Завершити Phase 2: Foundational.
3. Завершити US1: зафіксувати еталон і таблицю відповідності.
4. Завершити US2: перевірити предметну матрицю з підставним репозиторієм.
5. **STOP and VALIDATE**: Переконатися, що предметна поведінка ПР2-ПР4 та таблиця відповідності проходять окремо.

### Incremental Delivery

1. Setup + Foundational → спільна предметна й архітектурна основа.
2. US1 → перевірений Java-еталон.
3. US2 → перевірена предметна поведінка і матриця станів.
4. US3 → повний HTTP/SQLite-різновид застосунку.
5. US4 → повний quality gate pytest/DIP/MVC.
6. US5 → синхронізована документація й UML/CRC.
7. Polish → фінальна перевірка без робочих змін БД.

### Parallel Team Strategy

1. Команда завершує Setup і Foundational разом.
2. Після Foundation:
   - Розробник A: US1 і перевірка еталону.
   - Розробник B: US2 предметна модель і матриця.
   - Розробник C: паралельно готує HTTP/SQLite-тести для US3.
3. US3 інтегрується після стабілізації US2.
4. US4 перевіряє інтеграцію DIP/MVC.
5. US5 оновлює документацію паралельно з фінальною перевіркою.

## Notes

- [P] означає окремий файл або окремий безконфліктний робочий продукт.
- Усі завдання користувацьких історій мають [US1]-[US5].
- Setup, Foundation і Polish не мають story-label.
- Кожне завдання містить точний шлях або програмний артефакт.
- Не виконувати реалізацію в межах `/speckit-tasks`; створювати лише tasks.md.
