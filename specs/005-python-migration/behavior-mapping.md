# Таблиця відповідності Java- і Python-поведінки

| Еталонний Java-артефакт | Очікувана Python-поведінка | Спосіб перевірки |
|---|---|---|
| `RepairTask` та конструктори | Натуральний Python-клас `RepairTask`; перевірка description/price, Decimal scale 2 і стабільний `task_id` | `tests/unit/test_repair_task.py` |
| `RepairTask`, `SparePart`, `Estimate` та їхні конструктори ПР2-ПР3 | Python-моделі `RepairTask`, `SparePart`, `Estimate`; точні Decimal, цілододатні quantity й кошторис без float-похибок | `tests/unit/test_spare_part_estimate.py`, `tests/model/test_work_order_operations.py` |
| `RepairTask.ApprovalStatus` | Enum `ApprovalStatus` із PENDING, APPROVED, REJECTED, DEADLINE_EXPIRED | Unit-тест і перевірка серіалізації |
| `WorkOrderStatus` | Enum із рівно 13 значень у `work_order_status.py` | 13×13 параметризована pytest-мatrix |
| `WorkOrder.tryTransition` і `isAllowedTransition` | Метод `try_transition` та повна матриця дозволених переходів | `tests/unit/test_state_transitions.py` |
| `WorkOrder` CRUD-методи | Те саме предметне CRUD-повідомлення та предметний StatusKind без HTTP | `tests/model/test_work_order_operations.py` |
| Невідомий `taskId` | «Ремонтну роботу не знайдено»; 404 без зміни моделі й БД | HTTP-контракт і модельний тест |
| Завершена ремонтна робота | Редагування й видалення заборонені; 409 | HTTP-контракт і unit-тест |
| Додаткова робота | `additional=true` передає намір моделі; тільки предметний `propose_additional_task` | Модельний і HTTP-тест |
| `IWorkOrderRepository` | Протокол `WorkOrderRepository` із find/save/find-all операціями | Тест DIP із підставним репозиторієм |
| `SqliteWorkOrderRepository` | Єдиний модуль репозиторію з sqlite3 і транзакціями | `tests/repository/test_sqlite_repository.py` |
| Схема work_orders/repair_tasks/spare_parts | Ті самі таблиці, атрибути й зовнішній ключ; несумісну схему не змінювати; повна композиція RepairTask/SparePart/Estimate відновлюється | Тимчасова SQLite-база |
| `AutoServiceController` | Тонкий контролер створює доменний запит і викликає модель | MVC/unit-тест |
| `AutoServiceWebView` і `HttpResponse` | Вигляд перетворює OperationResult у JSON і 200/201/400/404/409 | `tests/contract/test_http_contract.py` |
| `WebServer` / `JavalinWebServer` | Протокол і єдина реалізація FastAPI з маршрутами | HTTP/ASGI-тест |
| GET /api/autoservice | 200, порожній або заповнений tasks, без seed-записів | HTTP-контракт |
| POST /api/autoservice | 201/400/409 і нормалізація ціни | HTTP-контракт |
| PUT /api/autoservice/{id} | 200/400/404/409; редагуються лише description і price | HTTP-контракт |
| DELETE /api/autoservice/{id} | 200/404/409 і видалений task у відповіді | HTTP-контракт |
| Перезапуск SQLite | Збережені taskId, опис, ціна, boolean/enum і стан відновлюються | Репозиторій і restart-тест |
| Усі відмови | Українське повідомлення та відсутність часткового оновлення | Набір pytest для моделі, HTTP і сховища |
| Статичні index.html/script.js/style.css | Перенести байт-на-байт без предметних правил у браузерному JS | SHA-256 порівняння з legacy-java і HTTP-доступ до сторінки |
| Ідентифікатори `taskId`/`task_id` | Зовнішній JSON використовує `taskId`; внутрішній Python-атрибут — `task_id` за явним mapping | Контрактний і модельний pytest |
| README та UML/CRC | Опис Python/uv/FastAPI та узгоджені назви класів | Перегляд diff документації |
| `legacy-java/` | Не змінювати src/pom.xml під час переносу | Git diff і контрольні хеші |

Посилання на еталонні джерела:
- [HTTP-контракт задачі 004](../../004-autoservice-mvc-web/contracts/autoservice-api.md)
- [Модель даних задачі 004](../../004-autoservice-mvc-web/data-model.md)
- [Специфікація задачі 005](spec.md)
- [Матриця станів Java](../../../docs/state.mmd)
