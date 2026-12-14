import pytest

from app.model.work_order_status import WorkOrderStatus


STATES = list(WorkOrderStatus)


ALLOWED = {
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


@pytest.mark.parametrize("source", STATES)
@pytest.mark.parametrize("target", STATES)
def test_full_transition_matrix(work_order, source, target):
    work_order.status = source
    assert work_order.is_allowed_transition(source, target) == (target in ALLOWED.get(source, set()))
