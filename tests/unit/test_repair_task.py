from decimal import Decimal

import pytest

from app.model.repair_task import ApprovalStatus, RepairTask, normalize_money


def test_money_uses_half_up():
    assert normalize_money("125.125") == Decimal("125.13")


def test_repair_task_defaults_and_stable_id():
    task = RepairTask("Діагностика", "125.125")
    assert task.task_id.startswith("RT-")
    assert task.description == "Діагностика"
    assert task.price == Decimal("125.13")
    assert task.approval_status == ApprovalStatus.PENDING
    assert task.completed is False


@pytest.mark.parametrize("description", ["", "   ", None])
def test_repair_task_rejects_empty_description(description):
    with pytest.raises(ValueError):
        RepairTask(description, "10")
