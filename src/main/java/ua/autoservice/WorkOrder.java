package ua.autoservice;

import com.google.inject.Inject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class WorkOrder {
    private String orderId;
    private WorkOrderStatus status;
    private final IWorkOrderRepository repository;
    private final List<RepairTask> tasks = new ArrayList<>();
    private final List<SparePart> parts = new ArrayList<>();
    private final Estimate estimate;
    private boolean additionalTaskProposed;

    @Inject
    public WorkOrder(IWorkOrderRepository repository) {
        this.repository = repository;
        this.orderId = "WO-DEMO";
        this.status = WorkOrderStatus.APPOINTMENT_REQUESTED;
        this.estimate = new Estimate("EST-" + orderId);
    }

    public WorkOrder(String orderId) {
        this.repository = null;
        this.orderId = orderId;
        this.status = WorkOrderStatus.APPOINTMENT_REQUESTED;
        this.estimate = new Estimate("EST-" + orderId);
    }

    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) {
        if (orderId == null || orderId.trim().isEmpty()) {
            throw new IllegalArgumentException("Ідентифікатор замовлення не може бути порожнім");
        }
        this.orderId = orderId.trim();
    }
    public void save() {
        if (repository == null) {
            throw new IllegalStateException("Репозиторій не було впроваджено через Guice");
        }
        repository.save(this);
    }
    public WorkOrderStatus getStatus() { return status; }
    public List<RepairTask> getTasks() { return Collections.unmodifiableList(tasks); }
    public List<SparePart> getSpareParts() { return Collections.unmodifiableList(parts); }
    public Estimate getEstimate() { return estimate; }
    public void restoreStatus(WorkOrderStatus status) {
        if (status != null) this.status = status;
    }
    public void restoreRepairTask(RepairTask task) {
        if (task != null) tasks.add(task);
        recalculateEstimate();
    }
    public void restoreSparePart(SparePart part) {
        if (part != null) parts.add(part);
        recalculateEstimate();
    }
    public void setAdditionalTaskProposed(boolean additionalTaskProposed) {
        this.additionalTaskProposed = additionalTaskProposed;
    }
    public boolean isAdditionalTaskProposed() { return additionalTaskProposed; }

    public boolean addTask(RepairTask task) {
        if (task == null) return false;
        if (task.isAdditional()) {
            System.out.println("Відмова: додаткову роботу неможливо додати напряму. "
                    + "Потрібна пропозиція через addAdditionalTask/proposeAdditionalTask.");
            return false;
        }
        if (!canAddTask()) {
            System.out.println("Відмова додавання роботи: недопустимий поточний стан "
                    + status + ".");
            return false;
        }
        tasks.add(task);
        recalculateEstimate();
        return true;
    }

    public boolean addAdditionalTask(RepairTask task) {
        if (additionalTaskProposed || status != WorkOrderStatus.ESTIMATE_PREPARED
                || task == null || !task.isAdditional()) {
            System.out.println("Відмова: пропозицію додаткової роботи неможливо повторно створити.");
            return false;
        }
        additionalTaskProposed = true;
        tasks.add(task);
        return tryTransition(WorkOrderStatus.APPROVAL_PENDING, "Запропоновано додаткову роботу");
    }

    public boolean addSparePart(SparePart part) {
        if (part == null) return false;
        if (!canAddSparePart()) {
            System.out.println("Відмова реєстрації запчастини: недопустимий поточний стан "
                    + status + ".");
            return false;
        }
        parts.add(part);
        recalculateEstimate();
        return true;
    }

    public boolean canAddTask() {
        return status != WorkOrderStatus.APPOINTMENT_REQUESTED
                && status != WorkOrderStatus.APPOINTMENT_CONFIRMED
                && status != WorkOrderStatus.APPROVAL_PENDING
                && status != WorkOrderStatus.COMPLETED
                && status != WorkOrderStatus.APPOINTMENT_CANCELLED
                && status != WorkOrderStatus.CANCELLED;
    }

    public boolean canAddSparePart() {
        return status != WorkOrderStatus.APPOINTMENT_REQUESTED
                && status != WorkOrderStatus.APPOINTMENT_CONFIRMED
                && status != WorkOrderStatus.APPROVAL_PENDING
                && status != WorkOrderStatus.COMPLETED
                && status != WorkOrderStatus.APPOINTMENT_CANCELLED
                && status != WorkOrderStatus.CANCELLED;
    }

    public boolean proposeAdditionalTask(RepairTask task) {
        return addAdditionalTask(task);
    }

    public void recalculateEstimate() {
        estimate.calculateTotal(tasks, parts);
    }

    public boolean tryTransition(WorkOrderStatus target, String action) {
        WorkOrderStatus previous = status;
        boolean allowed = isAllowedTransition(previous, target);
        if (!allowed) {
            System.out.println("Відмова операції \"" + action + "\": недопустимий перехід "
                    + previous + " → " + target + ".");
            return false;
        }
        if (target == WorkOrderStatus.COMPLETED && !allApprovedTasksCompleted()) {
            System.out.println("Відмова операції \"" + action + "\": "
                    + "не всі затверджені роботи виконані.");
            return false;
        }
        status = target;
        if (target == WorkOrderStatus.ESTIMATE_PREPARED
                || target == WorkOrderStatus.APPROVED
                || target == WorkOrderStatus.REJECTED
                || target == WorkOrderStatus.DEADLINE_EXPIRED) {
            recalculateEstimate();
        }
        System.out.println("Успіх операції \"" + action + "\": "
                + previous + " → " + status + ".");
        return true;
    }

    private boolean isAllowedTransition(WorkOrderStatus from, WorkOrderStatus to) {
        switch (from) {
            case APPOINTMENT_REQUESTED:
                return to == WorkOrderStatus.APPOINTMENT_CONFIRMED
                        || to == WorkOrderStatus.APPOINTMENT_CANCELLED;
            case APPOINTMENT_CONFIRMED:
                return to == WorkOrderStatus.DIAGNOSTICS
                        || to == WorkOrderStatus.APPOINTMENT_CANCELLED;
            case DIAGNOSTICS:
                return to == WorkOrderStatus.ESTIMATE_PREPARED
                        || to == WorkOrderStatus.CANCELLED;
            case ESTIMATE_PREPARED:
                return to == WorkOrderStatus.APPROVAL_PENDING
                        || to == WorkOrderStatus.WORK_IN_PROGRESS
                        || to == WorkOrderStatus.CANCELLED;
            case APPROVAL_PENDING:
                return to == WorkOrderStatus.APPROVED
                        || to == WorkOrderStatus.REJECTED
                        || to == WorkOrderStatus.DEADLINE_EXPIRED;
            case APPROVED:
                return to == WorkOrderStatus.WORK_IN_PROGRESS;
            case REJECTED:
            case DEADLINE_EXPIRED:
                return to == WorkOrderStatus.WORK_IN_PROGRESS;
            case WORK_IN_PROGRESS:
                return to == WorkOrderStatus.COMPLETED
                        || to == WorkOrderStatus.CANCELLED
                        || to == WorkOrderStatus.UNFINISHED;
            case UNFINISHED:
                return to == WorkOrderStatus.WORK_IN_PROGRESS
                        || to == WorkOrderStatus.CANCELLED;
            default:
                return false;
        }
    }

    public boolean allApprovedTasksCompleted() {
        for (RepairTask task : tasks) {
            if (!task.isAdditional() || task.getApprovalStatus() == RepairTask.ApprovalStatus.APPROVED) {
                if (!task.isCompleted()) return false;
            }
        }
        return true;
    }

    private boolean allAdditionalTasksApprovedAreCompleted() {
        for (RepairTask task : tasks) {
            if (task.isAdditional() && task.getApprovalStatus() == RepairTask.ApprovalStatus.APPROVED
                    && !task.isCompleted()) return false;
        }
        return true;
    }

    public boolean completeAllApproved() {
        if (status != WorkOrderStatus.WORK_IN_PROGRESS) {
            System.out.println("Відмова операції \"Завершити ремонт\": "
                    + "роботи не перебувають у стані виконання.");
            return false;
        }
        for (RepairTask task : tasks) {
            if (!task.isAdditional() || task.getApprovalStatus() == RepairTask.ApprovalStatus.APPROVED) {
                task.setCompleted(true);
            }
        }
        return tryTransition(WorkOrderStatus.COMPLETED, "Завершити ремонт");
    }

    public boolean cancel() {
        WorkOrderStatus target;
        if (status == WorkOrderStatus.APPOINTMENT_REQUESTED
                || status == WorkOrderStatus.APPOINTMENT_CONFIRMED) {
            target = WorkOrderStatus.APPOINTMENT_CANCELLED;
        } else if (status == WorkOrderStatus.DIAGNOSTICS
                || status == WorkOrderStatus.ESTIMATE_PREPARED
                || status == WorkOrderStatus.WORK_IN_PROGRESS
                || status == WorkOrderStatus.UNFINISHED) {
            target = WorkOrderStatus.CANCELLED;
        } else {
            target = WorkOrderStatus.CANCELLED;
        }
        return tryTransition(target, "Скасувати");
    }

    public boolean suspend() {
        return tryTransition(WorkOrderStatus.UNFINISHED, "Призупинити ремонт");
    }

    public boolean resume() {
        if (status != WorkOrderStatus.UNFINISHED) {
            System.out.println("Відмова операції \"Відновити ремонт\": "
                    + "відновлення можливе лише зі стану UNFINISHED.");
            return false;
        }
        return tryTransition(WorkOrderStatus.WORK_IN_PROGRESS, "Відновити ремонт");
    }
}
