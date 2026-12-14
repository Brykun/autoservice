from decimal import Decimal

from app.model.work_order import WorkOrder


class AutoServiceController:
    def __init__(self, work_order: WorkOrder):
        self.work_order = work_order
        self.work_order.initialize()

    def list_tasks(self):
        return self.work_order.list_tasks()

    def create_task(self, data: dict):
        description = data.get("description")
        price = data.get("price")
        additional = data.get("additional")
        if not isinstance(additional, bool):
            return self.work_order.create_task(
                " ", None, False
            )
        return self.work_order.create_task(description, price, additional)

    def update_task(self, task_id: str, data: dict):
        description = data.get("description")
        price = data.get("price")
        return self.work_order.update_task(task_id, description, price)

    def delete_task(self, task_id: str):
        return self.work_order.delete_task(task_id)
