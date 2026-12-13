# CRC-картки задачі 003

## WorkOrder

| Обов’язки | Співвиконавці |
|---|---|
| Керує життєвим циклом і 13 станами ПР2; володіє композицією RepairTask і SparePart; формує Estimate; отримує репозиторій через @Inject-конструктор; викликає repository.save(this). | IWorkOrderRepository; RepairTask; SparePart; Estimate; WorkOrderStatus |

## RepairTask

| Обов’язки | Співвиконавці |
|---|---|
| Зберігає description, точну BigDecimal-ціну, ознаку additional, approvalStatus і completed; керує погодженням і дедлайном роботи. | WorkOrder; Estimate |

## IWorkOrderRepository

| Обов’язки | Співвиконавці |
|---|---|
| Визначає contract save, findById та findAll для повного графу замовлення без прив’язки до SQLite. | WorkOrder; SqliteWorkOrderRepository |

## SqliteWorkOrderRepository

| Обов’язки | Співвиконавці |
|---|---|
| Єдиний клас із SQL і JDBC: схему, PRAGMA foreign_keys, транзакції, upsert, rollback, читання та гідратацію повної композиції. | IWorkOrderRepository; WorkOrder; RepairTask; SparePart; java.sql.Connection |

## AutoServiceModule

| Обов’язки | Співвиконавці |
|---|---|
| Розширює AbstractModule; прив’язує IWorkOrderRepository до SqliteWorkOrderRepository; методом @Provides повертає Connection для JDBC URL. | Guice AbstractModule; Guice Injector; IWorkOrderRepository; SqliteWorkOrderRepository; java.sql.Connection |

## Main

| Обов’язки | Співвиконавці |
|---|---|
| Створює Injector і сценарії ПР2; отримує WorkOrder через injector.getInstance; викликає save, findAll і формування локального HTML. | AutoServiceModule; Injector; Receptionist; IWorkOrderRepository; HtmlReportWriter |

## HtmlReportWriter

| Обов’язки | Співвиконавці |
|---|---|
| Повторно читує сутності через IWorkOrderRepository та формує локальну статичну target/autoservice.html. | IWorkOrderRepository; WorkOrder; RepairTask |

## Receptionist

| Обов’язки | Співвиконавці |
|---|---|
| Перевіряє повноту запису й часовий слот; підтверджує запис; створює WorkOrder лише через Injector для підтвердженого Appointment. | Person; IOrderProcessor; Injector; Appointment; Car; WorkOrder |

## Mechanic

| Обов’язки | Співвиконавці |
|---|---|
| Реєструє запчастини, перевіряє постачання й позначає затверджені роботи виконаними. | Person; IOrderProcessor; PartsSupplyService; SparePart; WorkOrder |

## Estimate

| Обов’язки | Співвиконавці |
|---|---|
| Рахує точний кошторис у UAH із BigDecimal і RoundingMode.HALF_UP. | WorkOrder; RepairTask; SparePart |

## SparePart

| Обов’язки | Співвиконавці |
|---|---|
| Зберігає назву, точну ціну та цілододатну кількість запчастини. | WorkOrder; Mechanic; Estimate |

## WorkOrderStatus

| Обов’язки | Співвиконавці |
|---|---|
| Визначає рівно 13 станів життєвого циклу ПР2. | WorkOrder |

## PartsSupplyService

| Обов’язки | Співвиконавці |
|---|---|
| Імітує постачання запчастини та повертає результат доступності сервісу. | Mechanic; SparePart |

## CarOwner

| Обов’язки | Співвиконавці |
|---|---|
| Погоджує або відхиляє додаткову RepairTask і володіє даними автомобіля у сценарії ПР2. | Person; IOrderProcessor; Car; RepairTask; WorkOrder |

## Appointment

| Обов’язки | Співвиконавці |
|---|---|
| Тримає власника, автомобіль, причину й бажаний часовий слот; перевіряє повноту запису. | CarOwner; Car; Receptionist |

## Car

| Обов’язки | Співвиконавці |
|---|---|
| Зберігає марку, модель і фіктивний реєстраційний номер демонстраційного автомобіля. | Appointment; CarOwner |

## Person

| Обов’язки | Співвиконавці |
|---|---|
| Базовий клас учасника ПР2 із повним ім’ям і абстрактною роллю. | CarOwner; Receptionist; Mechanic |

## Конкретні зміни порівняно з ПР2

- Додано класову архітектуру `IWorkOrderRepository` і `SqliteWorkOrderRepository` для відокремлення доменної логіки від SQL/JDBC.
- Додано `AutoServiceModule` з прив’язкою Guice і методом `@Provides` для `java.sql.Connection`.
- Клас `Task` перейменовано на `RepairTask`; усі атрибути роботи зберігаються і відновлюються через репозиторій.
- `WorkOrder` отримує репозиторій через позначений `@Inject` конструктор і викликає `save()` для атомарного збереження композиції.
- Додано локальний `HtmlReportWriter`, який формується лише з даних, повторно прочитаних через репозиторій.
- Діаграма станів лишає всі 13 станів ПР2; SQL-збереження не замінює та не дублює матрицю переходів.
- Додано сценарії повторного запуску, ідемпотентного upsert, rollback і узгодження SQLite/HTML/консолі.
