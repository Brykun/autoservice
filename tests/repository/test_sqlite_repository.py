from app.model.repair_task import RepairTask


def test_repository_round_trip(temporary_repository):
    from app.model.work_order import WorkOrder

    order = WorkOrder(temporary_repository)
    order.initialize()
    created = order.create_task("Діагностика", "125.125", False)
    assert created.ok

    stored = temporary_repository.find_by_id("WO-DEMO")
    assert stored is not None
    assert len(stored.tasks) == 1
    assert str(stored.tasks[0].price) == "125.13"
