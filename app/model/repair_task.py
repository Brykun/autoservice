from decimal import Decimal, InvalidOperation, ROUND_HALF_UP
from enum import Enum
import uuid


class ApprovalStatus(str, Enum):
    PENDING = "PENDING"
    APPROVED = "APPROVED"
    REJECTED = "REJECTED"
    DEADLINE_EXPIRED = "DEADLINE_EXPIRED"


def normalize_money(value: Decimal | str | int) -> Decimal:
    try:
        decimal_value = value if isinstance(value, Decimal) else Decimal(str(value))
    except (InvalidOperation, ValueError):
        raise ValueError("Ціна роботи некоректна")
    if decimal_value < 0:
        raise ValueError("Ціна роботи не може бути від’ємною")
    return decimal_value.quantize(Decimal("0.01"), rounding=ROUND_HALF_UP)


class RepairTask:
    def __init__(
        self,
        description: str,
        price: Decimal | str | int,
        additional: bool = False,
        task_id: str | None = None,
    ):
        if isinstance(price, str) and not isinstance(description, str):
            raise ValueError("Опис роботи не може бути порожнім")
        if isinstance(price, str) and isinstance(additional, (Decimal, int, float)) and isinstance(task_id, bool):
            description, price, additional, task_id = (
                price,
                additional,
                task_id,
                description,
            )
        if task_id is None:
            task_id = f"RT-{uuid.uuid4()}"
        if not isinstance(task_id, str) or not task_id.strip():
            raise ValueError("Ідентифікатор роботи не може бути порожнім")
        if not isinstance(description, str) or not description.strip():
            raise ValueError("Опис роботи не може бути порожнім")
        if not isinstance(additional, bool):
            raise ValueError("Ознака додаткової роботи має бути булевим значенням")
        self.task_id = task_id.strip()
        self.description = description.strip()
        self.price = normalize_money(price)
        self.additional = additional
        self.approval_status = ApprovalStatus.PENDING
        self.completed = False

    def approve(self) -> bool:
        if self.approval_status != ApprovalStatus.PENDING:
            return False
        self.approval_status = ApprovalStatus.APPROVED
        return True

    def reject(self) -> bool:
        if self.approval_status != ApprovalStatus.PENDING:
            return False
        self.approval_status = ApprovalStatus.REJECTED
        return True

    def expire_deadline(self) -> bool:
        if self.approval_status != ApprovalStatus.PENDING:
            return False
        self.approval_status = ApprovalStatus.DEADLINE_EXPIRED
        return True

    def set_completed(self, completed: bool) -> None:
        if not isinstance(completed, bool):
            raise ValueError("Ознака виконання має бути булевим значенням")
        self.completed = completed

    def setApprovalStatus(self, status: ApprovalStatus) -> None:
        self.approval_status = status

