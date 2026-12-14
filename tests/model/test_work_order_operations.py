from decimal import Decimal

from app.model.repair_task import RepairTask
from app.model.spare_part import SparePart
from app.model.work_order_status import WorkOrderStatus


def test_create_update_delete(work_order):
    created = work_order.create_task("Діагностика", "125.125", False)
    assert created.status_kind.value == "SUCCESS_CREATED"
    task_id = created.task.task_id

    updated = work_order.update_task(task_id, "Нова діагностика", "150.00")
    assert updated.ok
    assert updated.task.task_id == task_id
    assert updated.task.description == "Нова діагностика"

    deleted = work_order.delete_task(task_id)
    assert deleted.ok
    assert deleted.task.task_id == task_id


def test_unknown_and_completed_task(work_order):
    assert not work_order.update_task("UNKNOWN", "Опис", "10").ok
    assert work_order.delete_task("UNKNOWN").status_kind.value == "NOT_FOUND"
    created = work_order.create_task("Ремонт", "10", False)
    created.task.completed = True
    assert not work_order.update_task(created.task.task_id, "Змінено", "20").ok
    assert not work_order.delete_task(created.task.task_id).ok


def test_additional_task_and_estimate(work_order):
    additional = RepairTask("Додаткові роботи", "20", True)
    assert work_order.propose_additional_task(additional)
    assert work_order.status == WorkOrderStatus.APPROVAL_PENDING
    work_order.parts.append(SparePart("PART-1", "Фільтр", "5", 2))
    work_order.recalculate_estimate()
    assert work_order.estimate.total == Decimal("10.00")
