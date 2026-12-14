# CRC-картки Python-перенесення

| Клас | Обов’язки | Співвиконавці |
|---|---|---|
| `RepairTask` | Зберігає і перевіряє опис, точну Decimal-ціну, додатковість, погодження й виконання. | `WorkOrder`, `Estimate` |
| `WorkOrder` | Володіє композицією, реалізує 13 станів і атомарні CRUD-відмови; отримує репозиторій через конструктор. | `WorkOrderRepository`, `RepairTask`, `SparePart`, `Estimate` |
| `WorkOrderRepository` | Protocol для пошуку й збереження повного замовлення. | `WorkOrder`, `SqliteWorkOrderRepository` |
| `SqliteWorkOrderRepository` | Єдиний шар sqlite3 SQL, перевірки сумісної схеми, транзакції та rollback. | `sqlite3.Connection`, усі предметні сутності |
| `AutoServiceController` | Створює предметний запит і передає його моделі. | `WorkOrder` |
| `AutoServiceWebView` | Перетворює `OperationResult` на HTTP-код і JSON, без предметних правил. | `OperationResult`, `RepairTask` |
| `FastAPIWebServer` | Реєструє GET/POST/PUT/DELETE і запускає uvicorn на порту 8080. | `FastAPI`, `AutoServiceController`, `AutoServiceWebView` |
| `Estimate` | Точно рахує кошторис із `Decimal` і `ROUND_HALF_UP`. | `RepairTask`, `SparePart` |
| `SparePart` | Зберігає точну ціну, назву і цілододатну кількість. | `Estimate`, `WorkOrder` |
