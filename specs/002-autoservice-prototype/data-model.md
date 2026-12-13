# Модель даних і класів

Усі Java-файли застосунку розміщуються безпосередньо в `src/ua/autoservice/` та оголошуються в пакеті `ua.autoservice`. Тестовий файл має той самий пакет і розташовується в `tests/ua/autoservice/`. Назви програмних елементів англійські; повідомлення й коментарі українські.

## Основні типи

| Тип | Основні дані та відповідальність |
|---|---|
| `Person` *(abstract)* | Спільне `fullName`, абстрактний `getRole()` і фінальний `getFullName()`. |
| `CarOwner` | Дані власника й автомобілі; подання запису, погодження або відхилення додаткової роботи. |
| `Receptionist` | Перевірка повноти даних і зайнятості слота, підтвердження запису, приймання автомобіля та створення кошторису/замовлення згідно зі сценарієм. |
| `Mechanic` | Виконання затверджених робіт і реєстрація запчастин через впроваджений `PartsSupplyService`. |
| `Car` | Атрибут марки `make`, модель і вигаданий номер; конструктор приймає `make`, `model`, `registrationNumber`. |
| `Appointment` | Дані власника, автомобіля, причина звернення та бажаний час; повнота даних для запису. |
| `WorkOrder` | Статус типу `WorkOrderStatus`, номер, роботи й запчастини; єдина централізована перевірка переходів через `tryTransition`. |
| `WorkOrderStatus` *(enum)* | Усі 13 станів життєвого циклу, перелічені нижче. |
| `Task` | Опис, ціна, базовий/додатковий характер, статус погодження та виконання, строк рішення. |
| `SparePart` | Назва, ціна та кількість. |
| `Estimate` | Розрахунок базових і погоджених робіт та зареєстрованих запчастин. |
| `IOrderProcessor` *(interface)* | Необхідний навчальній вимозі контракт `processOrder(WorkOrder)` для рольового поліморфізму. |
| `PartsSupplyService` | Єдиний простий клас-консольна імітація постачання; передається в `Mechanic` через конструктор або setter. Окремий інтерфейс і клас реалізації не додаються. |

`WorkOrderStatus` містить рівно ці 13 констант: `APPOINTMENT_REQUESTED`, `APPOINTMENT_CONFIRMED`, `DIAGNOSTICS`, `ESTIMATE_PREPARED`, `APPROVAL_PENDING`, `APPROVED`, `REJECTED`, `DEADLINE_EXPIRED`, `WORK_IN_PROGRESS`, `UNFINISHED`, `COMPLETED`, `APPOINTMENT_CANCELLED`, `CANCELLED`.

Статуси погодження роботи: `PENDING`, `APPROVED`, `REJECTED`, `DEADLINE_EXPIRED`. Це значення окремо від загального статусу замовлення; невирішена додаткова робота після одного кроку демонстрації вважається простроченою та не потрапляє до кошторису чи виконання.

У записі й моделі автомобіля поле марки називається англійським атрибутом `make`.

## Дозволені переходи

Таблиця визначає всі дозволені зміни статусу `WorkOrder`. Перехід не зазначений у таблиці, заборонений. Вона відповідає `docs/state.mmd` та правилу скасування FR-010 у [spec.md](spec.md).

| Поточний стан | Дозволений наступний стан | Умова |
|---|---|---|
| `APPOINTMENT_REQUESTED` | `APPOINTMENT_CONFIRMED` | Дані повні, слот вільний. |
| `APPOINTMENT_REQUESTED` | `APPOINTMENT_CANCELLED` | Власник скасовує запис. |
| `APPOINTMENT_CONFIRMED` | `DIAGNOSTICS` | Приймальник приймає автомобіль. |
| `APPOINTMENT_CONFIRMED` | `APPOINTMENT_CANCELLED` | Власник скасовує запис. |
| `DIAGNOSTICS` | `ESTIMATE_PREPARED` | Створено замовлення-наряд і початковий кошторис. |
| `DIAGNOSTICS` | `CANCELLED` | Скасування замовлення в ранньому стані. |
| `ESTIMATE_PREPARED` | `APPROVAL_PENDING` | Запропоновано додаткову роботу. |
| `ESTIMATE_PREPARED` | `WORK_IN_PROGRESS` | Додаткових робіт немає. |
| `ESTIMATE_PREPARED` | `CANCELLED` | Скасування замовлення в ранньому стані. |
| `APPROVAL_PENDING` | `APPROVED` | Власник погодив додаткову роботу. |
| `APPROVAL_PENDING` | `REJECTED` | Власник відхилив додаткову роботу. |
| `APPROVAL_PENDING` | `DEADLINE_EXPIRED` | Минув один крок демонстрації без рішення. |
| `APPROVED` | `WORK_IN_PROGRESS` | Погоджену роботу включено до кошторису й виконання. |
| `REJECTED` | `WORK_IN_PROGRESS` | Відхилену роботу виключено з кошторису. |
| `DEADLINE_EXPIRED` | `WORK_IN_PROGRESS` | Прострочену роботу виключено з кошторису. |
| `WORK_IN_PROGRESS` | `COMPLETED` | Усі затверджені роботи виконані. |
| `WORK_IN_PROGRESS` | `CANCELLED` | Дозволене скасування замовлення. |
| `WORK_IN_PROGRESS` | `UNFINISHED` | Ремонт призупинено. |
| `UNFINISHED` | `WORK_IN_PROGRESS` | Виконання відновлено. |
| `UNFINISHED` | `CANCELLED` | Дозволене остаточне скасування замовлення. |

Скасування запису дозволене тільки з `APPOINTMENT_REQUESTED` або `APPOINTMENT_CONFIRMED` і веде до `APPOINTMENT_CANCELLED`. Скасування замовлення дозволене тільки з `DIAGNOSTICS`, `ESTIMATE_PREPARED`, `WORK_IN_PROGRESS` або `UNFINISHED` і веде до `CANCELLED`. Стан `APPROVAL_PENDING`, `APPROVED`, `REJECTED`, `DEADLINE_EXPIRED`, `COMPLETED`, `APPOINTMENT_CANCELLED` або `CANCELLED` не дозволяє скасування. `COMPLETED`, `APPOINTMENT_CANCELLED` і `CANCELLED` — термінальні стани.

Неповні дані або зайнятий слот лишають запис у `APPOINTMENT_REQUESTED`: це відмова в операції, а не дозвіл на повторний перехід у той самий стан. Будь-яка заборонена спроба переходу залишає без змін поточний статус, роботи, їхні статуси, запчастини та суму кошторису й виводить українське повідомлення про відмову.

## Зв'язки та обмеження

- `CarOwner`, `Receptionist` і `Mechanic` успадковують `Person`; ролі реалізують потрібний специфікацією `IOrderProcessor`.
- `CarOwner` пов'язаний з `Car`; `Receptionist` обробляє `Appointment` і створення замовлення.
- `WorkOrder` утримує роботи, запчастини та `Estimate`; статус замовлення зберігається лише в `WorkOrder`.
- `Estimate` враховує базові роботи, лише погоджені додаткові роботи та зареєстровані запчастини.
- `Mechanic` має явну залежність від `PartsSupplyService`, передану конструктором або setter-методом.
- Змінювати статус напряму поза `WorkOrder.tryTransition` не можна; метод спершу перевіряє дозволеність переходу і лише тоді змінює статус.
