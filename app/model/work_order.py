from decimal import Decimal

from app.model.estimate import Estimate
from app.model.operation_result import OperationResult, StatusKind
from app.model.repair_task import RepairTask
from app.model.spare_part import SparePart
from app.model.work_order_repository import WorkOrderRepository
from app.model.work_order_status import WorkOrderStatus


class WorkOrder:
    def __init__(self, repository: WorkOrderRepository):
        if repository is None:
            raise ValueError("Репозиторій не було впроваджено через конструктор")
        self.order_id = "WO-DEMO"
        self.status = WorkOrderStatus.ESTIMATE_PREPARED
        self.repository = repository
        self.tasks: list[RepairTask] = []
        self.parts: list[SparePart] = []
        self.estimate = Estimate("EST-" + self.order_id)
        self.additional_task_proposed = False
        self.initialized = False

    def initialize(self) -> None:
        if self.initialized:
            return
        stored = self.repository.find_by_id(self.order_id)
        if stored is not None:
            self.status = stored.status
            self.additional_task_proposed = stored.additional_task_proposed
            for task in stored.tasks:
                self.restore_repair_task(task)
            for part in stored.parts:
                self.restore_spare_part(part)
        self.initialized = True

    def list_tasks(self) -> OperationResult:
        return OperationResult(True, "Список ремонтних робіт завантажено", None, list(self.tasks), StatusKind.SUCCESS)

    def find_task(self, task_id: str | None) -> RepairTask | None:
        if task_id is None:
            return None
        return next((task for task in self.tasks if task.task_id == task_id), None)

    def can_add_task(self) -> bool:
        return self.status not in {
            WorkOrderStatus.APPOINTMENT_REQUESTED,
            WorkOrderStatus.APPOINTMENT_CONFIRMED,
            WorkOrderStatus.APPROVAL_PENDING,
            WorkOrderStatus.COMPLETED,
            WorkOrderStatus.APPOINTMENT_CANCELLED,
            WorkOrderStatus.CANCELLED,
        }

    def can_edit_or_delete(self) -> bool:
        return self.status not in {
            WorkOrderStatus.COMPLETED,
            WorkOrderStatus.APPOINTMENT_CANCELLED,
            WorkOrderStatus.CANCELLED,
        }

    def recalculate_estimate(self) -> None:
        self.estimate.calculate_total(self.tasks, self.parts)

    def add_task(self, task: RepairTask) -> bool:
        if task is None:
            return False
        if task.additional:
            return False
        if not self.can_add_task():
            return False
        self.tasks.append(task)
        self.recalculate_estimate()
        return True

    def add_spare_part(self, part: SparePart) -> bool:
        if part is None or self.status in {
            WorkOrderStatus.APPOINTMENT_REQUESTED,
            WorkOrderStatus.APPOINTMENT_CONFIRMED,
        }:
            return False
        self.parts.append(part)
        self.recalculate_estimate()
        return True

    def propose_additional_task(self, task: RepairTask) -> bool:
        if (
            task is None
            or not task.additional
            or self.additional_task_proposed
            or self.status != WorkOrderStatus.ESTIMATE_PREPARED
        ):
            return False
        self.additional_task_proposed = True
        self.tasks.append(task)
        self.recalculate_estimate()
        return self.try_transition(WorkOrderStatus.APPROVAL_PENDING, "Запропоновано додаткову роботу")

    def create_task(self, description: str | RepairTask, price: Decimal | str | None = None, additional: bool = False) -> OperationResult:
        previous_count = len(self.tasks)
        previous_status = self.status
        previous_proposed = self.additional_task_proposed
        try:
            task = description if isinstance(description, RepairTask) else RepairTask(description, price, additional)
            task.approval_status = task.approval_status.__class__.PENDING
            task.completed = False
            if task.additional:
                added = self.propose_additional_task(task)
            else:
                added = self.add_task(task)
            if not added:
                while len(self.tasks) > previous_count:
                    self.tasks.pop()
                self.status = previous_status
                self.additional_task_proposed = previous_proposed
                self.recalculate_estimate()
                return OperationResult(False, "Додавання роботи заборонено поточним станом замовлення", None, None, StatusKind.CONFLICT)
            self.repository.save(self)
            return OperationResult(True, "Ремонтну роботу успішно додано", task, None, StatusKind.SUCCESS_CREATED)
        except (ValueError, TypeError) as exc:
            return OperationResult(False, str(exc), None, None, StatusKind.INVALID)
        except RuntimeError:
            while len(self.tasks) > previous_count:
                self.tasks.pop()
            self.status = previous_status
            self.additional_task_proposed = previous_proposed
            self.recalculate_estimate()
            return OperationResult(False, "Не вдалося зберегти ремонтну роботу", None, None, StatusKind.CONFLICT)

    def update_task(self, task_id: str, description: str, price: Decimal | str) -> OperationResult:
        existing = self.find_task(task_id)
        if existing is None:
            return OperationResult(False, "Ремонтну роботу не знайдено", None, None, StatusKind.NOT_FOUND)
        if existing.completed:
            return OperationResult(False, "Завершену ремонтну роботу не можна редагувати", None, None, StatusKind.CONFLICT)
        if not self.can_edit_or_delete():
            return OperationResult(False, "Редагування роботи заборонено поточним станом замовлення", None, None, StatusKind.CONFLICT)
        try:
            replacement = RepairTask(description, price, existing.additional, existing.task_id)
            replacement.approval_status = existing.approval_status
            replacement.completed = existing.completed
            index = self.tasks.index(existing)
            self.tasks[index] = replacement
            self.recalculate_estimate()
            self.repository.save(self)
            return OperationResult(True, "Ремонтну роботу успішно оновлено", replacement, None, StatusKind.SUCCESS)
        except (ValueError, TypeError) as exc:
            return OperationResult(False, str(exc), None, None, StatusKind.INVALID)
        except RuntimeError:
            self.tasks[index] = existing
            self.recalculate_estimate()
            return OperationResult(False, "Не вдалося зберегти ремонтну роботу", None, None, StatusKind.CONFLICT)

    def delete_task(self, task_id: str) -> OperationResult:
        existing = self.find_task(task_id)
        if existing is None:
            return OperationResult(False, "Ремонтну роботу не знайдено", None, None, StatusKind.NOT_FOUND)
        if existing.completed:
            return OperationResult(False, "Завершену ремонтну роботу не можна видалити", None, None, StatusKind.CONFLICT)
        if not self.can_edit_or_delete():
            return OperationResult(False, "Видалення роботи заборонено поточним станом замовлення", None, None, StatusKind.CONFLICT)
        index = self.tasks.index(existing)
        self.tasks.pop(index)
        self.recalculate_estimate()
        try:
            self.repository.save(self)
            return OperationResult(True, "Ремонтну роботу успішно видалено", existing, None, StatusKind.SUCCESS)
        except RuntimeError:
            self.tasks.insert(index, existing)
            self.recalculate_estimate()
            return OperationResult(False, "Не вдалося видалити ремонтну роботу", None, None, StatusKind.CONFLICT)

    def is_allowed_transition(self, source: WorkOrderStatus, target: WorkOrderStatus) -> bool:
        allowed = {
            WorkOrderStatus.APPOINTMENT_REQUESTED: {WorkOrderStatus.APPOINTMENT_CONFIRMED, WorkOrderStatus.APPOINTMENT_CANCELLED},
            WorkOrderStatus.APPOINTMENT_CONFIRMED: {WorkOrderStatus.DIAGNOSTICS, WorkOrderStatus.APPOINTMENT_CANCELLED},
            WorkOrderStatus.DIAGNOSTICS: {WorkOrderStatus.ESTIMATE_PREPARED, WorkOrderStatus.CANCELLED},
            WorkOrderStatus.ESTIMATE_PREPARED: {WorkOrderStatus.APPROVAL_PENDING, WorkOrderStatus.WORK_IN_PROGRESS, WorkOrderStatus.CANCELLED},
            WorkOrderStatus.APPROVAL_PENDING: {WorkOrderStatus.APPROVED, WorkOrderStatus.REJECTED, WorkOrderStatus.DEADLINE_EXPIRED},
            WorkOrderStatus.APPROVED: {WorkOrderStatus.WORK_IN_PROGRESS},
            WorkOrderStatus.REJECTED: {WorkOrderStatus.WORK_IN_PROGRESS},
            WorkOrderStatus.DEADLINE_EXPIRED: {WorkOrderStatus.WORK_IN_PROGRESS},
            WorkOrderStatus.WORK_IN_PROGRESS: {WorkOrderStatus.COMPLETED, WorkOrderStatus.CANCELLED, WorkOrderStatus.UNFINISHED},
            WorkOrderStatus.UNFINISHED: {WorkOrderStatus.WORK_IN_PROGRESS, WorkOrderStatus.CANCELLED},
        }
        return target in allowed.get(source, set())

    def try_transition(self, target: WorkOrderStatus, action: str = "") -> bool:
        if not self.is_allowed_transition(self.status, target):
            return False
        if target == WorkOrderStatus.COMPLETED and not self.all_approved_tasks_completed():
            return False
        self.status = target
        if target in {
            WorkOrderStatus.ESTIMATE_PREPARED,
            WorkOrderStatus.APPROVED,
            WorkOrderStatus.REJECTED,
            WorkOrderStatus.DEADLINE_EXPIRED,
        }:
            self.recalculate_estimate()
        return True

    def all_approved_tasks_completed(self) -> bool:
        return all(task.completed for task in self.tasks if not task.additional or task.approval_status.value == "APPROVED")

    def restore_status(self, status: WorkOrderStatus) -> None:
        self.status = status

    def restore_repair_task(self, task: RepairTask) -> None:
        self.tasks.append(task)
        self.recalculate_estimate()

    def restore_spare_part(self, part: SparePart) -> None:
        self.parts.append(part)
        self.recalculate_estimate()

    def set_additional_task_proposed(self, value: bool) -> None:
        self.additional_task_proposed = value
