from typing import Protocol


class WorkOrderRepository(Protocol):
    def find_by_id(self, order_id: str):
        ...

    def find_all(self) -> list:
        ...

    def save(self, work_order) -> None:
        ...
