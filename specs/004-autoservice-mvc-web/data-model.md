# Модель даних задачі 004

## Сутності предметної області

### RepairTask

Поля:
- `taskId: String` — стабільний ключ, первинний ключ `repair_tasks.task_id`; обов’язковий після збереження.
- `description: String` — непорожній після обрізання пробілів.
- `price: BigDecimal` — невід’ємний, нормалізований до scale 2 методом `HALF_UP`.
- `additional: boolean` — ознака додаткової роботи.
- `approvalStatus: enum(PENDING, APPROVED, REJECTED, DEADLINE_EXPIRED)` — початкове значення `PENDING`.
- `completed: boolean` — початкове значення `false`.

Правила:
- Конструктор відмовляє порожньому опису й від’ємній ціні.
- Редагування дозволяє змінювати лише `description` і `price`.
- `taskId`, `approvalStatus`, `completed`, `additional` не змінюються редагуванням з вебформи.
- Завершена робота не редагується й не видаляється.
- Однакові descriptions/ціни можуть належати різним роботам.

## WorkOrder

Поля:
- `orderId: String` — сумісний ідентифікатор `WO-DEMO`.
- `status: WorkOrderStatus` — на новому об’єкті `ESTIMATE_PREPARED`.
- `tasks: List<RepairTask>` — відновлювана колекція робіт.
- `repository: IWorkOrderRepository` — Constructor Injection.
- `estimate: Estimate` — публічний кошторис замовлення.

Операції:
- читання не змінює колекцію або БД;
- звичайне додавання перевіряється через `canAddTask`;
- додаткова робота передається через `proposeAdditionalTask` на основі прапорця `additional`;
- редагування перевіряє існування `taskId`, стан робіт і стан замовлення;
- видалення перевіряє існування `taskId`, ознаку завершення й дозволені стани списку;
- кожна відмова повертає український результат і не змінює колекцію або SQLite.

## IWorkOrderRepository

Контракт моделі для читання й збереження:
- `findById(orderId)`
- `findAll()`
- `save(workOrder)`

Репозиторій не містить предметних правил і не повертає HTTP-схеми.

## Модельні результати

### OperationResult

- `ok: boolean`
- `message: String`
- `task: RepairTask?`
- `tasks: List<RepairTask>?`
- `statusKind: enum(SUCCESS_CREATED, SUCCESS, INVALID, NOT_FOUND, CONFLICT)?`

Клас статусу є предметним розрізом відмови і не є HTTP-кодом.

## SQLite

Наявні таблиці залишаються без нового класу-сервісу й нових таблиць:
- `work_orders(order_id, status, estimate_total, additional_task_proposed)`
- `repair_tasks(task_id, order_id, description, price_text, additional, approval_status, completed)`
- `spare_parts(...)`

Зв’язки:
- `repair_tasks.order_id` → `work_orders.order_id`;
- видалення замовлення каскадно видаляє його роботи.

Атомарність:
- зміну роботи записувати в одній транзакції з оновленням кошторису;
- видалення виконувати транзакційно;
- при помилці SQL виконувати rollback і повернути українську відмову сервісного рівня.

