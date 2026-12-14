from dataclasses import dataclass
from enum import Enum
from typing import Optional

from app.model.repair_task import RepairTask


class StatusKind(str, Enum):
    SUCCESS_CREATED = "SUCCESS_CREATED"
    SUCCESS = "SUCCESS"
    INVALID = "INVALID"
    NOT_FOUND = "NOT_FOUND"
    CONFLICT = "CONFLICT"


@dataclass(frozen=True)
class OperationResult:
    ok: bool
    message: str
    task: Optional[RepairTask] = None
    tasks: Optional[list[RepairTask]] = None
    status_kind: StatusKind = StatusKind.SUCCESS

