import sqlite3
from pathlib import Path

from app.controller.auto_service_controller import AutoServiceController
from app.infrastructure.fastapi_web_server import FastAPIWebServer
from app.infrastructure.sqlite_work_order_repository import SqliteWorkOrderRepository
from app.model.work_order import WorkOrder
from app.view.auto_service_web_view import AutoServiceWebView


def create_app(database_path: str | Path = "data/autoservice.db"):
    connection = sqlite3.connect(database_path, check_same_thread=False)
    connection.row_factory = sqlite3.Row
    repository = SqliteWorkOrderRepository(connection)
    work_order = WorkOrder(repository)
    controller = AutoServiceController(work_order)
    view = AutoServiceWebView()
    return FastAPIWebServer(controller, view)


def main() -> None:
    create_app().run()


if __name__ == "__main__":
    main()
