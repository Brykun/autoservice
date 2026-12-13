# CRC-картки задачі 003

| Клас | Обов’язки | Колаборації |
|---|---|---|
| `WorkOrder` | Життєвий цикл, 13 станів, композиція ремонтних робіт, кошторис, `save()` | `IWorkOrderRepository`, `RepairTask`, `SparePart`, `Estimate`, `WorkOrderStatus` |
| `RepairTask` | Опис, точна ціна, ознака додатковості, погодження, виконання | `WorkOrder`, `Estimate` |
| `IWorkOrderRepository` | Контракт save/findById/findAll | `WorkOrder` |
| `SqliteWorkOrderRepository` | Схема, SQL, транзакції, rollback, upsert, гідратація графа | `IWorkOrderRepository`, `WorkOrder`, `RepairTask`, `SparePart`, `Connection` |
| `AutoServiceModule` | Guice binding і надання SQLite `Connection` | `IWorkOrderRepository`, `SqliteWorkOrderRepository`, Guice, JDBC |
| `Main` | Створення WorkOrder через Injector, сценарії ПР2, консольні підсумки і HTML | `Injector`, `Receptionist`, `IWorkOrderRepository`, `HtmlReportWriter` |
| `HtmlReportWriter` | Локальний статичний HTML з повторно прочитаних сутностей | `IWorkOrderRepository`, `WorkOrder`, `RepairTask` |
