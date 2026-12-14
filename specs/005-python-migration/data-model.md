# Модель даних перенесення

## RepairTask

Поля:
- `task_id: str` — стабільний первинний ключ `repair_tasks.task_id`.
- `description: str` — непорожній після обрізання пробілів.
- `price: Decimal` — невід’ємне точне значення scale 2 з `ROUND_HALF_UP`.
- `additional: bool`.
- `approval_status: ApprovalStatus`.
- `completed: bool`.

Правила:
- Новий запис одразу має `PENDING`, `completed=false` і новий стабільний `RT-*`.
- Повторно переданий або невідомий `task_id` не створює інший запис.
- Редагування змінює лише `description` і `price`.
- Завершений запис не редагується й не видаляється.
- Атрибути зберігаються і відновлюються в сумісній SQLite-схемі.

## WorkOrder

Поля:
- `order_id: str`, початково `WO-DEMO`.
- `status: WorkOrderStatus`, початково `ESTIMATE_PREPARED`.
- `tasks: tuple/list[RepairTask]`.
- `spare_parts: tuple/list[SparePart]`.
- `estimate: Estimate`.
- `repository: WorkOrderRepository`, переданий конструктором.

Операції:
- `initialize()` завантажує наявне замовлення і композицію без seed-записів.
- `list_tasks()` повертає предметний результат читання.
- `create_task()` обирає звичайний чи додатковий предметний шлях.
- `update_task()` перевіряє ключ, введення, стан і ознаку завершення.
- `delete_task()` перевіряє ключ, стан і ознаку завершення.
- Усі помилки не змінюють колекцію до успішного збереження або відкочують зміну після помилки репозиторію.

## WorkOrderStatus

Рівно 13 значень:
`APPOINTMENT_REQUESTED`, `APPOINTMENT_CONFIRMED`, `DIAGNOSTICS`, `ESTIMATE_PREPARED`, `APPROVAL_PENDING`, `APPROVED`, `REJECTED`, `DEADLINE_EXPIRED`, `WORK_IN_PROGRESS`, `UNFINISHED`, `COMPLETED`, `APPOINTMENT_CANCELLED`, `CANCELLED`.

Матриця переходів та відмови мають точно відповідати Java `WorkOrder.isAllowedTransition`, доменним методам і станам у [даних задачі 003](../../003-autoservice-di/data-model.md).

## SparePart

Поля:
- `part_id: str` — стабільний первинний ключ таблиці `spare_parts.part_id`.
- `name: str` — непорожня назва запчастини.
- `price: Decimal` — точне невід’ємне значення scale 2 з `ROUND_HALF_UP`.
- `quantity: int` — цілододатне значення.

Правила:
- Наявна предметна поведірка Java ПР2/ПР3 має зберігати точну ціну і перевірку кількості.
- Повні атрибути мають зберігатися й відновлюватися через сумісну SQLite-схему.

## Estimate

Поля:
- `total: Decimal` — точна сума кошторису в UAH із масштабом 2.

Правила:
- Кошторис має включати точні значення `RepairTask` і `SparePart` за еталонною Java-логікою.
- Неприпустимі float-похибки не допускаються.

## OperationResult

Поля:
- `ok: bool`.
- `message: str` — українське повідомлення.
- `task: RepairTask | None`.
- `tasks: list[RepairTask] | None`.
- `status_kind: SUCCESS_CREATED | SUCCESS | INVALID | NOT_FOUND | CONFLICT`.

Цей тип не містить HTTP-коду й не імпортує FastAPI.

## WorkOrderRepository

Протокол моделі:
- `find_by_id(order_id) -> WorkOrder | None`.
- `find_all() -> list[WorkOrder]`.
- `save(work_order) -> None`.

Тестова підставна реалізація перевіряє DIP і предметну логіку без реального SQLite.

## SQLite-схема

Наявні таблиці Java-застосунку є еталоном:

```text
work_orders(
  order_id TEXT PRIMARY KEY,
  status TEXT NOT NULL,
  estimate_total TEXT NOT NULL,
  additional_task_proposed INTEGER NOT NULL DEFAULT 0
)

repair_tasks(
  task_id TEXT PRIMARY KEY,
  order_id TEXT NOT NULL,
  description TEXT NOT NULL,
  price_text TEXT NOT NULL,
  additional INTEGER NOT NULL,
  approval_status TEXT NOT NULL,
  completed INTEGER NOT NULL,
  FOREIGN KEY(order_id) REFERENCES work_orders(order_id) ON DELETE CASCADE
)

spare_parts(
  part_id TEXT PRIMARY KEY,
  order_id TEXT NOT NULL,
  name TEXT NOT NULL,
  price_text TEXT NOT NULL,
  quantity INTEGER NOT NULL CHECK(quantity > 0),
  FOREIGN KEY(order_id) REFERENCES work_orders(order_id) ON DELETE CASCADE
)
```

Планова перевірка сумісності повинна не змінювати несумісну схему. Сумісна схема читається і оновлюється атомарно; помилка SQL викликає rollback і предметну відмову.
