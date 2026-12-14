import sqlite3
from pathlib import Path

from app.model.estimate import Estimate
from app.model.repair_task import ApprovalStatus, RepairTask
from app.model.spare_part import SparePart
from app.model.work_order_status import WorkOrderStatus


class SqliteWorkOrderRepository:
    def __init__(self, connection: sqlite3.Connection):
        if connection is None:
            raise ValueError("З’єднання SQLite має бути передане явним конструктором")
        self.connection = connection
        self.connection.execute("PRAGMA foreign_keys = ON")
        self.ensure_compatible_schema()

    def ensure_compatible_schema(self) -> None:
        tables = {
            row[0]
            for row in self.connection.execute(
                "SELECT name FROM sqlite_master WHERE type = 'table'"
            )
        }
        if not tables:
            self.connection.executescript(
                """
                CREATE TABLE work_orders(
                  order_id TEXT PRIMARY KEY,
                  status TEXT NOT NULL,
                  estimate_total TEXT NOT NULL,
                  additional_task_proposed INTEGER NOT NULL DEFAULT 0
                );
                CREATE TABLE repair_tasks(
                  task_id TEXT PRIMARY KEY,
                  order_id TEXT NOT NULL,
                  description TEXT NOT NULL,
                  price_text TEXT NOT NULL,
                  additional INTEGER NOT NULL,
                  approval_status TEXT NOT NULL,
                  completed INTEGER NOT NULL,
                  FOREIGN KEY(order_id) REFERENCES work_orders(order_id) ON DELETE CASCADE
                );
                CREATE TABLE spare_parts(
                  part_id TEXT PRIMARY KEY,
                  order_id TEXT NOT NULL,
                  name TEXT NOT NULL,
                  price_text TEXT NOT NULL,
                  quantity INTEGER NOT NULL CHECK(quantity > 0),
                  FOREIGN KEY(order_id) REFERENCES work_orders(order_id) ON DELETE CASCADE
                );
                """
            )
            self.connection.commit()
            return
        required = {
            "work_orders": {"order_id", "status", "estimate_total", "additional_task_proposed"},
            "repair_tasks": {"task_id", "order_id", "description", "price_text", "additional", "approval_status", "completed"},
            "spare_parts": {"part_id", "order_id", "name", "price_text", "quantity"},
        }
        for table, columns in required.items():
            actual = {
                row[1]
                for row in self.connection.execute(f"PRAGMA table_info({table})")
            }
            if not columns.issubset(actual):
                raise ValueError(f"Несумісна схема SQLite: таблиця {table} відсутня або неповна")

    @classmethod
    def open(cls, path: str | Path) -> "SqliteWorkOrderRepository":
        path = Path(path)
        path.parent.mkdir(parents=True, exist_ok=True)
        connection = sqlite3.connect(path, check_same_thread=False)
        connection.row_factory = sqlite3.Row
        return cls(connection)

    def find_by_id(self, order_id: str):
        from app.model.work_order import WorkOrder

        row = self.connection.execute(
            "SELECT * FROM work_orders WHERE order_id = ?", (order_id,)
        ).fetchone()
        if row is None:
            return None
        try:
            status = WorkOrderStatus(row["status"])
        except ValueError as exc:
            raise ValueError("Несумісне значення стану SQLite") from exc
        work_order = WorkOrder(self)
        work_order.status = status
        work_order.set_additional_task_proposed(bool(row["additional_task_proposed"]))
        task_rows = self.connection.execute(
            "SELECT * FROM repair_tasks WHERE order_id = ?", (order_id,)
        ).fetchall()
        for row in task_rows:
            task = RepairTask(row["description"], row["price_text"], bool(row["additional"]), row["task_id"])
            task.approval_status = ApprovalStatus(row["approval_status"])
            task.completed = bool(row["completed"])
            work_order.restore_repair_task(task)
        part_rows = self.connection.execute(
            "SELECT * FROM spare_parts WHERE order_id = ?", (order_id,)
        ).fetchall()
        for row in part_rows:
            part = SparePart(row["part_id"], row["name"], row["price_text"], int(row["quantity"]))
            work_order.restore_spare_part(part)
        work_order.initialized = True
        return work_order

    def find_all(self) -> list:
        rows = self.connection.execute("SELECT order_id FROM work_orders").fetchall()
        return [work for work in (self.find_by_id(row["order_id"]) for row in rows) if work is not None]

    def save(self, work_order) -> None:
        try:
            work_order.recalculate_estimate()
            self.connection.execute("BEGIN")
            self.connection.execute(
                """
                INSERT INTO work_orders(order_id, status, estimate_total, additional_task_proposed)
                VALUES (?, ?, ?, ?)
                ON CONFLICT(order_id) DO UPDATE SET
                  status=excluded.status,
                  estimate_total=excluded.estimate_total,
                  additional_task_proposed=excluded.additional_task_proposed
                """,
                (
                    work_order.order_id,
                    work_order.status.value,
                    str(work_order.estimate.total),
                    int(work_order.additional_task_proposed),
                ),
            )
            self.connection.execute(
                "DELETE FROM repair_tasks WHERE order_id = ?", (work_order.order_id,)
            )
            for task in work_order.tasks:
                self.connection.execute(
                    """
                    INSERT INTO repair_tasks(
                      task_id, order_id, description, price_text, additional,
                      approval_status, completed
                    ) VALUES (?, ?, ?, ?, ?, ?, ?)
                    """,
                    (
                        task.task_id,
                        work_order.order_id,
                        task.description,
                        str(task.price),
                        int(task.additional),
                        task.approval_status.value,
                        int(task.completed),
                    ),
                )
            self.connection.execute(
                "DELETE FROM spare_parts WHERE order_id = ?", (work_order.order_id,)
            )
            for part in work_order.parts:
                self.connection.execute(
                    """
                    INSERT INTO spare_parts(part_id, order_id, name, price_text, quantity)
                    VALUES (?, ?, ?, ?, ?)
                    """,
                    (part.part_id, work_order.order_id, part.name, str(part.price), part.quantity),
                )
            self.connection.commit()
        except sqlite3.Error as exc:
            self.connection.rollback()
            raise RuntimeError("Не вдалося зберегти ремонтну роботу") from exc
