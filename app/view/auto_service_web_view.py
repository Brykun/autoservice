from app.model.operation_result import OperationResult, StatusKind
from app.model.repair_task import RepairTask


def task_json(task: RepairTask) -> dict:
    return {
        "taskId": task.task_id,
        "description": task.description,
        "price": format(task.price, ".2f"),
        "additional": task.additional,
        "approvalStatus": task.approval_status.value,
        "completed": task.completed,
    }


class AutoServiceWebView:
    def render(self, result: OperationResult) -> tuple[int, dict]:
        status_codes = {
            StatusKind.SUCCESS_CREATED: 201,
            StatusKind.SUCCESS: 200,
            StatusKind.INVALID: 400,
            StatusKind.NOT_FOUND: 404,
            StatusKind.CONFLICT: 409,
        }
        status_code = status_codes[result.status_kind]
        payload = {"ok": result.ok, "message": result.message}
        if result.task is not None:
            payload["task"] = task_json(result.task)
        if result.tasks is not None:
            payload["tasks"] = [task_json(task) for task in result.tasks]
        return status_code, payload
