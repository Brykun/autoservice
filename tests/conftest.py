import sqlite3
from pathlib import Path

import pytest

from app.infrastructure.sqlite_work_order_repository import SqliteWorkOrderRepository
from app.model.work_order import WorkOrder


@pytest.fixture
def temporary_repository(tmp_path: Path) -> SqliteWorkOrderRepository:
    connection = sqlite3.connect(tmp_path / "test.db")
    connection.row_factory = sqlite3.Row
    return SqliteWorkOrderRepository(connection)


@pytest.fixture
def work_order(temporary_repository: SqliteWorkOrderRepository) -> WorkOrder:
    order = WorkOrder(temporary_repository)
    order.initialize()
    return order
