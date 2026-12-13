# Tasks: Збереження замовлень автосервісу в SQLite

**Вхідні дані**: план і вимоги з `/specs/003-autoservice-di/`

**Передумови**: `plan.md`, `spec.md`, `data-model.md`, `contracts/console-and-storage-contract.md`, `quickstart.md`, `checklists/requirements.md`, `checklists/task003.md`, конституція версії 1.2.0

**Організація**: Завдання розбиті за користувацькими історіями для незалежної реалізації та перевірки.

## Формат завдань

- `[P]` означає завдання, яке можна виконувати паралельно з іншими завданнями, що не змінюють спільні файли.
- `[US1]`—`[US4]` позначають належність до користувацької історії; setup, foundational і polish не мають story-мітки.

## Phase 1: Setup (Shared Infrastructure)

**Мета**: Перетворити наявний проєкт ПР2 на стандартну структуру Maven і підготувати відтворюваний каркас задачі 003.

- [X] T001 Перевірити, що поточна робоча гілка — `di`, а файлові зміни не торкаються специфікацій задач 001 і 002 в репозиторії.
- [X] T002 Створити кореневий `pom.xml` із Maven compiler release 21, UTF-8, Google Guice 7.0.0, sqlite-jdbc 3.49.1.0 і JUnit Jupiter лише в test scope.
- [X] T003 Налаштувати Maven Exec Plugin із головним класом `ua.autoservice.Main` у `pom.xml` і відтворюваними командами збірки, тесту та запуску.
- [X] T004 Створити стандартні каталоги Maven `src/main/java/ua/autoservice/` і `src/test/java/ua/autoservice/` у корені репозиторію.
- [X] T005 Перенести всі production-класи з `src/ua/autoservice/` до `src/main/java/ua/autoservice/` без видалення наявної предметної поведінки ПР2.
- [X] T006 Перенести всі перевірки з `tests/ua/autoservice/` до `src/test/java/ua/autoservice/` і адаптувати їх до JUnit Jupiter/Maven без втрати перевірок ПР2.
- [X] T007 Перейменувати клас і всі посилання `Task` на `RepairTask` у `src/main/java/ua/autoservice/` і `src/test/java/ua/autoservice/`, зберігши атрибути й методи ПР2.
- [X] T008 Перевірити і за потреби оновити `.gitignore`, щоб каталог `target/` ігнорувався, а `README.md` залишався відстежуваним Git-файлом.
- [X] T009 [P] Створити і підтримувати baseline-артефакт `specs/003-autoservice-di/pr2-baseline.md` за комітом `936fe00` та оригінальним `tests/ua/autoservice/StateTransitionTests.java`: фактичні сценарії, 13 станів, українські повідомлення та очікувані наслідки без переходу до Java-реалізації.

## Phase 2: Foundational (Blocking Prerequisites)

**Мета**: Створити спільні архітектурні елементи, які блокують усі user stories.

**⚠️ Критично**: Завдання цієї фази мають бути завершені до реалізації окремих історій.

- [X] T010 Визначити точне представлення грошових значень `BigDecimal` зі scale 2 і `RoundingMode.HALF_UP` у класах предметної області в `src/main/java/ua/autoservice/`.
- [X] T011 Створити контракт `IWorkOrderRepository` зі `save(WorkOrder)`, читанням за ідентифікатором і читанням усіх замовлень у `src/main/java/ua/autoservice/IWorkOrderRepository.java`.
- [X] T012 Створити стабільну модель ідемпотентних ключів для `WorkOrder` і `RepairTask` у предметних класах і схемі SQLite відповідно до `specs/003-autoservice-di/data-model.md`.
- [X] T013 Створити клас `SqliteWorkOrderRepository` з єдиним JDBC URL `jdbc:sqlite:target/autoservice.db` і єдиною відповідальністю за схему, SQL, save/read у `src/main/java/ua/autoservice/SqliteWorkOrderRepository.java`.
- [X] T014 Створити модуль `AutoServiceModule` із прив’язкою `IWorkOrderRepository` до `SqliteWorkOrderRepository` і методом `@Provides` для `Connection` у `src/main/java/ua/autoservice/AutoServiceModule.java`.
- [X] T015 Додати приватне final-поле `IWorkOrderRepository repository`, позначений `@Inject` конструктор і метод `save()` до `WorkOrder` у `src/main/java/ua/autoservice/WorkOrder.java`.
- [X] T016 Забезпечити створення всіх демонстраційних `WorkOrder`, включно зі створеннями через `Receptionist`, через `Injector.getInstance(WorkOrder.class)`, без singleton scope і без прямого виклику конструктора. Зберегти перевірку підтвердження запису і відповідності часовому слоту.
- [X] T017 Налаштувати схему SQLite для таблиць `work_orders` і `repair_tasks`, foreign key і стабільні primary/unique ключі в `src/main/java/ua/autoservice/SqliteWorkOrderRepository.java`.
- [X] T018 Налаштувати автоматичне виявлення JUnit у Maven Surefire так, щоб усі адаптовані перевірки ПР2 і перевірки задачі 003 фактично виконувалися командою `mvn test`.

**Контрольна точка**: Maven-каркас, Guice binding, репозиторій і предметна залежність готові до незалежної перевірки історій.

## Phase 3: User Story 1 - Створення і збереження замовлення (Priority: P1) 🎯 MVP

**Мета**: Створити й атомарно зберегти одне замовлення разом із усіма `RepairTask` через Guice і контракт репозиторію.

**Independent Test**: Запустити один сценарій, перевірити в БД одне замовлення й очікуваний список ремонтних робіт, потім примусово спричинити помилку і переконатися в повному rollback.

### Тести для User Story 1

- [X] T019 [P] [US1] Додати JUnit-тест Constructor Injection і прив’язки Guice до `IWorkOrderRepository` у `src/test/java/ua/autoservice/`.
- [X] T020 [P] [US1] Додати тести контракту збереження й читання повної композиції у `src/test/java/ua/autoservice/`.
- [X] T021 [P] [US1] Додати тест примусової помилки всередині запису композиції та перевірки повного rollback замовлення й робіт у `src/test/java/ua/autoservice/`.
- [X] T022 [P] [US1] Додати тести збереження та відновлення всіх атрибутів `RepairTask`: `description`, `price`, `additional`, `approvalStatus`, `completed` у `src/test/java/ua/autoservice/`.

### Реалізація для User Story 1

- [X] T023 [US1] Реалізувати створення схеми й увімкнення `PRAGMA foreign_keys = ON` для кожного з’єднання в `SqliteWorkOrderRepository.java`.
- [X] T024 [US1] Реалізувати атомарний `save(WorkOrder)` в одній транзакції: вимкнути auto-commit, upsert замовлення й робіт, commit або rollback у `src/main/java/ua/autoservice/SqliteWorkOrderRepository.java`.
- [X] T025 [US1] Реалізувати читання повного графа замовлення й ремонтних робіт із SQLite у `src/main/java/ua/autoservice/SqliteWorkOrderRepository.java`.
- [X] T026 [US1] Реалізувати детерміновані ідемпотентні upsert-операції за stable primary/unique ключами для повторного запуску у `SqliteWorkOrderRepository.java`.
- [X] T027 [US1] Викликати `save()` зі сценарію PР2 через ін’єктований репозиторій і вивести українське повідомлення про успіх у `src/main/java/ua/autoservice/Main.java`.
- [X] T028 [US1] Гарантувати збереження кошторису, стану, запчастин і решти наявних атрибутів ПР2 у вузьких колонках або пов’язаних таблицях без SQL поза репозиторієм.

**Контрольна точка**: Один демонстраційний запит зберігає повну композицію атомарно і відновлює її через репозиторій.

## Phase 4: User Story 2 - Повторне читання та узгодження звітів (Priority: P1)

**Мета**: Повторно читати дані з SQLite через репозиторій, формувати статичну HTML-сторінку і забезпечити однаковий вміст у консоль, БД і HTML.

**Independent Test**: Виконати звичайний і повторний запуски, порівняти ідентифікатори, назви робіт і суми кошторису в консольному виводі, SQLite і `target/autoservice.html`.

### Тести для User Story 2

- [X] T029 [P] [US2] Додати тест повторного запуску без видалення `target/`: очікувана логічна кількість замовлень і робіт не зростає у `src/test/java/ua/autoservice/`.
- [X] T030 [P] [US2] Додати тест читання замовлення за ідентифікатором і читання всіх замовлень із повними зв’язками у `src/test/java/ua/autoservice/`.
- [X] T031 [P] [US2] Додати тест узгодження ідентифікаторів, станів, сум і всіх атрибутів `RepairTask` між SQLite і HTML у `src/test/java/ua/autoservice/`.
- [X] T032 [P] [US2] Додати тести грошових значень: нульова ціна, від’ємна ціна, scale 2 і `RoundingMode.HALF_UP` у `src/test/java/ua/autoservice/`.

### Реалізація для User Story 2

- [X] T033 [US2] Реалізувати статичний локальний формувач HTML з повторного читання через `IWorkOrderRepository` у `src/main/java/ua/autoservice/` або окремому мінімальному класі відповідальності.
- [X] T034 [US2] Записувати HTML зі списком замовлень, поточним станом, усіма полями `RepairTask` і кошторисом у `target/autoservice.html`.
- [X] T035 [US2] Викликати формування HTML після завершення сценаріїв ПР2 у `src/main/java/ua/autoservice/Main.java`, без HTTP-сервера або вебфреймворка.
- [X] T036 [US2] Уніфікувати консольні підсумки з даними репозиторію: ідентифікатори замовлень, назви робіт і суми кошторису в `src/main/java/ua/autoservice/Main.java`.
- [X] T037 [US2] Перевірити повторне читання без повторного виконання методів життєвого циклу або програвання переходів ПР2 у `src/main/java/ua/autoservice/`.

**Контрольна точка**: Консоль, SQLite і HTML показують один і той самий вигаданий набор даних після звичайного й повторного запуску.

## Phase 5: User Story 3 - Збереження життєвого циклу ПР2 (Priority: P1)

**Мета**: Зберегти всі сценарії ПР2, українські повідомлення, 13 станів і правила відмови без спрощення наявної поведінки.

**Independent Test**: Запустити сценарії ПР2 і перевірити 13 станів, успішні й недопустимі переходи, погодження/відхилення/дедлайн, постачання і консистентність даних.

### Тести для User Story 3

- [X] T038 [P] [US3] Адаптувати повну матрицю переходів усіх 13 станів ПР2 до JUnit у `src/test/java/ua/autoservice/StateTransitionTests.java`.
- [X] T039 [P] [US3] Додати перевірки незмінності стану, кошторису, робіт і погоджень після кожної недопустимої операції у `src/test/java/ua/autoservice/`.
- [X] T040 [P] [US3] Додати перевірки скасування, повторного скасування, призупинення, відновлення й завершення ПР2 у `src/test/java/ua/autoservice/`.
- [X] T041 [P] [US3] Додати перевірки погодження, відхилення і дедлайну додаткових робіт та впливу на кошторис у `src/test/java/ua/autoservice/`.
- [X] T042 [P] [US3] Додати перевірки успішного й неуспішного постачання запчастин, нульової/від’ємної ціни та непозитивної кількості у `src/test/java/ua/autoservice/`.

### Реалізація для User Story 3

- [X] T043 [US3] Зберегти `Receptionist` сценарії підтвердження запису, повторного підтвердження, неповного запису й створення замовлення лише для підтвердженого запису у `src/main/java/ua/autoservice/Receptionist.java`.
- [X] T044 [US3] Зберегти сценарії приймання, діагностики, кошторису, погодження, постачання, скасування, призупинення й відновлення в `src/main/java/ua/autoservice/Main.java`.
- [X] T045 [US3] Залишити матрицю із 13 станів і метод `tryTransition` у предметній логіці `WorkOrder`, не переносячи SQL у домен і не змінюючи українські відмови ПР2.
- [X] T046 [US3] Реалізувати збереження поточного стану як даних і відновлення стану без повторного виклику business-переходів у `SqliteWorkOrderRepository.java`.
- [X] T047 [US3] Перевірити існуючі коментарі й повідомлення ПР2 у всіх production-класах; примусово видалити або замінити псевдоанглійські коди лише там, де це порушує вимогу української мови.

**Контрольна точка**: Усі сценарії ПР2 залишаються виконуваними, а недопустимі операції не змінюють предметні дані.

## Phase 6: User Story 4 - Перевірка збірки й документації (Priority: P2)

**Мета**: Забезпечити відтворюваний Maven lifecycle і актуальну UML/CRC/README-документацію фактичної реалізації.

**Independent Test**: Виконати `mvn package`, `mvn test` і `mvn -q exec:java -Dexec.mainClass=ua.autoservice.Main`, потім перевірити всі текстові UML і CRC-файли.

### Тести для User Story 4

- [X] T048 [P] [US4] Адаптувати оригінальний baseline ПР2 з коміту `936fe00` і зберегти фактичне виконання всіх 719 перевірок ПР2 у Maven Surefire: потрібні всі перевірки матриці 13×13, Receptionist, постачання, грошові межі та скасування/призупинення/відновлення, а не лише виведення числа 719.
- [X] T049 [P] [US4] Додати додаткові перевірки ПР3 для Maven, Guice, репозиторію, atomicity, ідемпотентності, відновлення `RepairTask` і узгодження HTML/SQLite у `src/test/java/ua/autoservice/`.
- [X] T050 [P] [US4] Додати перевірку відсутності двійкових плаваючих типів у грошових розрахунках і точного представлення сум в SQLite у `src/test/java/ua/autoservice/`.
- [X] T051 [P] [US4] Додати перевірку фактичного Maven виявлення тестів і відмовного Maven-результату при невдалих перевірках у `pom.xml` і `src/test/java/ua/autoservice/`.

### Реалізація для User Story 4

- [X] T052 [US4] Під час реалізації оновити застарілий відносно задачі 003 `README.md` описом Maven-проєкту, вимогами Java 21/Maven, командами package/test/exec і шляхами `target/autoservice.db`, `target/autoservice.html`.
- [X] T053 [P] [US4] Оновити `docs/class.mmd`: додати `RepairTask`, `IWorkOrderRepository`, `SqliteWorkOrderRepository`, `AutoServiceModule`, базовий модуль Guice, `Connection` і всі зв’язки.
- [X] T054 [P] [US4] Оновити `docs/sequence.mmd`: показати Injector, Constructor Injection, `WorkOrder.save()`, atomic transaction, читання і формування HTML.
- [X] T055 [P] [US4] Оновити `docs/state.mmd`: зберегти всі 13 станів ПР2 і додати зрозуміле розмежування між state-логікою і SQL-збереженням.
- [X] T056 [P] [US4] Оновити `docs/usecase.puml`: додати сценарії збереження, повторного читання і перевірки узгодженості HTML/SQLite.
- [X] T057 [P] [US4] Оновити `docs/crc.xlsx` або пов’язаний текстовий CRC-артефакт фактичними обов’язками й колабораціями `WorkOrder`, `RepairTask`, репозиторію, модуля й `Main`.
- [X] T058 [US4] Оновити `.gitignore` записом `target/` для локальних артефактів Maven. Не ігнорувати `README.md`; налаштувати `exec.mainClass=ua.autoservice.Main` у `pom.xml`, не в `.gitignore`.

**Контрольна точка**: Maven lifecycle успішний, усі перевірки виконані, а документація відображає фактичну архітектуру задачі 003.

## Final Phase: Polish & Cross-Cutting Concerns

**Мета**: Виконати приймальну перевірку консистентності, документації й усіх вказаних артефактів.

- [X] T059 Перевірити шляхом пошуку всі позначення `Task` у production і test коді; залишити англійську назву лише для нового класу `RepairTask`.
- [X] T060 Перевірити відсутність SQL/JDBC у будь-якому класі, окрім `SqliteWorkOrderRepository`, та відсутність прямого створення `Connection` поза модулем Guice.
- [X] T061 Перевірити консольний вивід: усі українські повідомлення ПР2 збережені, вигадані дані не містять реальних номерів чи персональних даних.
- [X] T062 Перевірити відповідність усіх демонстраційних ідентифікаторів, назв робіт і сум кошторису в консольному виводі, SQLite і `target/autoservice.html`.
- [X] T063 Виконати повну послідовність приймання: `mvn clean package`, `mvn test`, запуск через Exec Plugin і повторний запуск без `mvn clean`.
- [X] T064 Перевірити, що повторний запуск не збільшує логічну кількість замовлень і робіт і що схема існує в повторно відкритій базі.
- [X] T065 Перевірити відсутність часткових змін у SQLite після примусової помилки збереження і готовність rollback-сценарію.
- [X] T066 Перевірити всі чотири текстові UML-файли, пов’язаний CRC-документ і README на узгодженість між собою і фактичними Java-класами.
- [X] T067 Звірити зміни з `checklists/task003.md`, `checklists/requirements.md` і конституцією версії 1.2.0; усі відкриті невідповідності виправити до коміту.
- [X] T068 Перевірити, що робота залишена лише в гілці `di`, специфікації задач 001/002 не змінені і жодного автоматичного коміту не створено.

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: Не має залежностей і може починатися одразу.
- **Foundational (Phase 2)**: Залежить від завершення Setup і блокує всі user stories.
- **User Story 1 (Phase 3)**: Залежить від Foundational.
- **User Story 2 (Phase 4)**: Залежить від Foundational і репозиторію з User Story 1 для повної перевірки узгодження.
- **User Story 3 (Phase 5)**: Залежить від Foundational і може розвиватися паралельно до Phase 4.
- **User Story 4 (Phase 6)**: Залежить від завершення реалізацій усіх P1-історій.
- **Polish (Final Phase)**: Залежить від усіх бажаних user stories.

### User Story Dependencies

- **US1 (P1)**: Базова атомарна композиція; потрібна для перевірки SQLite і MVP.
- **US2 (P1)**: Використовує репозиторій US1 для читання й HTML-узгодження.
- **US3 (P1)**: Незалежна предметна історія, але зберігає ті самі графи для US1/US2.
- **US4 (P2)**: Крос-категорія; перевіряє збірку, усі тестові сценарії і документацію.

### Within Each User Story

- Тести й contract/rollback-перевірки проектуються до реалізації відповідного сценарію.
- Модель і доменні атрибути передують репозиторію.
- Репозиторій передує інтеграції HTML і повному консольному запуску.
- Core implementation завершується перед cross-channel перевіркою.

## Parallel Opportunities

- T005—T008 і T053—T057 можна виконувати паралельно лише в різних файлах і після відображення поточних змін у робочому дереві.
- У фазі Foundational T010—T014 можна планувати паралельно, але T015—T018 залежать від стабілізованих назв контракту й модуля.
- У US1 тестові файли T019—T022 мають бути розділені на незалежні класи JUnit.
- У US2 JUnit-тести T029—T032 і HTML-тест/реалізація T033—T037 можна розділяти на окремі тестові й production-файли.
- У US3 матричні й доменні перевірки T038—T042 можна виконувати паралельно до перевірки T043—T047.
- У US4 документаційні артефакти T052—T058 і тестові завдання T048—T051 можна оновлювати паралельно після стабілізації каркасу Maven.

## Parallel Example: User Story 1

```text
Task: "T019 Додати JUnit-тест Constructor Injection у src/test/java/ua/autoservice/"
Task: "T020 Додати JUnit-тест контракту репозиторію у src/test/java/ua/autoservice/"
Task: "T021 Додати rollback-тест у src/test/java/ua/autoservice/"
Task: "T022 Додати перевірки атрибутів RepairTask у src/test/java/ua/autoservice/"
```

## Parallel Example: User Story 2

```text
Task: "T029 Додати тест повторного запуску у src/test/java/ua/autoservice/"
Task: "T030 Додати тест читання всіх замовлень у src/test/java/ua/autoservice/"
Task: "T033 Реалізувати статичний HTML у src/main/java/ua/autoservice/"
Task: "T034 Записати локальний HTML у target/autoservice.html"
```

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Завершити Phase 1: Setup.
2. Завершити Phase 2: Foundational.
3. Завершити Phase 3: US1 і перевірити atomic save/rollback.
4. Зупинитися й перевірити MVP незалежно через `mvn test`.

### Incremental Delivery

1. Завершити Setup і Foundational.
2. Додати US1 — атомарне збереження композиції.
3. Додати US2 — читання, HTML і cross-channel узгодження.
4. Додати US3 — повний життєвий цикл ПР2.
5. Додати US4 — Maven, усі перевірки і документацію.

### Команда

1. Фаза Maven і перенесення джерел може виконуватися однією парою розробників.
2. Після завершення Foundational різні виконавці можуть паралельно брати US1, US2 і US3.
3. US4 завершується після стабілізації P1-історій і перевіряє їх разом.

## Notes

- Усі tasks мають checkbox, послідовний Task ID і точний релевантний шлях.
- [P] позначає лише різні файли або незалежні перевірки; foundational залежності не позначені [P].
- Зберігати поточну гілку `di`, не змінювати код задачами цього документування/планування до окремої реалізаційної фази і не створювати автоматичних комітів.

## Phase 7: Convergence

- [X] T069 [CRITICAL] Усунути порушення межі SQL/JDBC у `src/main/java/ua/autoservice/AutoServiceModule.java`: прибрати виконання `PRAGMA foreign_keys = ON` поза репозиторієм або доручити увімкнення foreign keys виключно `SqliteWorkOrderRepository`, зберігши `@Provides Connection` і точний JDBC URL per Constitution IX та FR-005 (contradicts)
- [X] T070 Оновити `docs/class.mmd`, щоб він показував фактичні `WorkOrder`, `RepairTask`, `IWorkOrderRepository`, `SqliteWorkOrderRepository`, `AutoServiceModule`, Guice base module, `Connection`, композиції та колаборації; усунути застаріле позначення `Task` per FR-018 і SC-007 (partial)
- [X] T071 Оновити `docs/sequence.mmd`, щоб окремо показувати Injector, створення `WorkOrder`, `@Provides Connection`, Constructor Injection репозиторію, атомарний save/rollback і читання даних через репозиторій per FR-019 (partial)
- [X] T072 Оновити фактичний двійковий CRC-артефакт `docs/crc.xlsx`: відобразити поточні обов’язки й колаборації `WorkOrder`, `RepairTask`, репозиторію, модуля, `Main` і `HtmlReportWriter`; синхронізувати його з оновленим текстовим `docs/crc.md` per FR-017 і FR-020 (partial)

## Phase 8: Convergence

- [X] T073 Доповнити `docs/crc.md` картками для всіх 17 фактичних класів ПР3, синхронізованими з `docs/crc.xlsx`: обов’язки ліворуч, співвиконавці праворуч і назва класу вгорі кожної картки per FR-017, FR-020 (partial)

## Phase 9: Convergence

- [X] T074 [CRITICAL] Усунути поза-Guice шляхи створення `WorkOrder` у `src/main/java/ua/autoservice/WorkOrder.java`: залишити єдиний позначений `@Inject` конструктор із `IWorkOrderRepository`, прибрати конструктор `WorkOrder(String)` або забезпечити його недоступність поза відновленням через репозиторій, і гарантувати, що `save()` неможливо викликати без впровадженого репозиторію per Constitution V, FR-004 та FR-015 (contradicts)
- [X] T075 Зробити ідемпотентне збереження композиції повним: у `src/main/java/ua/autoservice/SqliteWorkOrderRepository.java` видаляти застарілі рядки `repair_tasks` і `spare_parts`, яких уже немає в поточному `WorkOrder`, і використовувати стабільні логічні ідентифікатори замість ідентифікації ремонтних робіт лише за поточним індексом списку per FR-008 та SC-002 (partial)

- [X] T076 Усунути ненавмисне дублювання демо-діагностики в `src/main/java/ua/autoservice/Main.java`, зберегти сценарій ПР2 та забезпечити однаковий кошторис у пам’яті, SQLite і HTML для `WO-DEMO-001`; посилити стабільні ідентифікатори для окремих легітимних ремонтних робіт з однаковою назвою й додати регресійні тести у `src/test/java/ua/autoservice/WorkOrderRepositoryTests.java`.
