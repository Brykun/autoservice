package ua.autoservice;

import com.google.inject.Inject;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class WorkOrder {
    public enum StatusKind { SUCCESS_CREATED, SUCCESS, INVALID, NOT_FOUND, CONFLICT }

    public static class OperationResult {
        private final boolean ok;
        private final String message;
        private final RepairTask task;
        private final List<RepairTask> tasks;
        private final StatusKind statusKind;

        public OperationResult(boolean ok, String message, RepairTask task,
                               List<RepairTask> tasks, StatusKind statusKind) {
            this.ok = ok;
            this.message = message;
            this.task = task;
            this.tasks = tasks == null ? null : Collections.unmodifiableList(new ArrayList<>(tasks));
            this.statusKind = statusKind;
        }

        public boolean isOk() { return ok; }
        public String getMessage() { return message; }
        public RepairTask getTask() { return task; }
        public List<RepairTask> getTasks() { return tasks; }
        public StatusKind getStatusKind() { return statusKind; }
    }

    private String orderId;
    private WorkOrderStatus status;
    private final IWorkOrderRepository repository;
    private final List<RepairTask> tasks = new ArrayList<>();
    private final List<SparePart> parts = new ArrayList<>();
    private final Estimate estimate;
    private boolean additionalTaskProposed;
    private boolean initialized;

    @Inject
    public WorkOrder(IWorkOrderRepository repository) {
        this.repository = repository;
        this.orderId = "WO-DEMO";
        this.status = WorkOrderStatus.ESTIMATE_PREPARED;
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

    public void initialize() {
        if (initialized) return;
        repository.findById(orderId).ifPresent(stored -> {
            restoreStatus(stored.getStatus());
            setAdditionalTaskProposed(stored.isAdditionalTaskProposed());
            for (RepairTask task : stored.getTasks()) {
                restoreRepairTask(task);
            }
            for (SparePart part : stored.getSpareParts()) {
                restoreSparePart(part);
            }
        });
        initialized = true;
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

    public OperationResult listTasks() {
        return new OperationResult(true, "Список ремонтних робіт завантажено",
                null, tasks, StatusKind.SUCCESS);
    }

    public OperationResult createTask(String description, BigDecimal price, boolean additional) {
        try {
            return createTask(new RepairTask(description, price, additional));
        } catch (IllegalArgumentException exception) {
            return new OperationResult(false, exception.getMessage(), null, null, StatusKind.INVALID);
        }
    }

    public OperationResult createTask(RepairTask requestedTask) {
        int previousTaskCount = tasks.size();
        WorkOrderStatus previousStatus = status;
        boolean previousAdditionalTaskProposed = additionalTaskProposed;
        try {
            if (requestedTask == null) {
                throw new IllegalArgumentException("Ремонтна робота не може бути порожньою");
            }
            RepairTask task = requestedTask;
            task.setApprovalStatus(RepairTask.ApprovalStatus.PENDING);
            task.setCompleted(false);
            boolean added;
            if (task.isAdditional()) {
                added = proposeAdditionalTask(task);
            } else {
                added = addTask(task);
            }
            if (!added) {
                return new OperationResult(false, "Додавання роботи заборонено поточним станом замовлення",
                        null, null, StatusKind.CONFLICT);
            }
            save();
            return new OperationResult(true, "Ремонтну роботу успішно додано",
                    task, null, StatusKind.SUCCESS_CREATED);
        } catch (IllegalArgumentException exception) {
            return new OperationResult(false, exception.getMessage(), null, null, StatusKind.INVALID);
        } catch (RuntimeException exception) {
            while (tasks.size() > previousTaskCount) {
                tasks.remove(tasks.size() - 1);
            }
            status = previousStatus;
            additionalTaskProposed = previousAdditionalTaskProposed;
            recalculateEstimate();
            return new OperationResult(false, "Не вдалося зберегти ремонтну роботу",
                    null, null, StatusKind.CONFLICT);
        }
    }

    public OperationResult updateTask(String taskId, RepairTask proposedTask) {
        if (proposedTask == null) {
            return new OperationResult(false, "Ремонтна робота не може бути порожньою",
                    null, null, StatusKind.INVALID);
        }
        return updateTask(taskId, proposedTask.getDescription(), proposedTask.getPrice());
    }

    public OperationResult updateTask(String taskId, String description, BigDecimal price) {
        RepairTask existing = findTask(taskId);
        if (existing == null) {
            return new OperationResult(false, "Ремонтну роботу не знайдено",
                    null, null, StatusKind.NOT_FOUND);
        }
        if (existing.isCompleted()) {
            return new OperationResult(false, "Завершену ремонтну роботу не можна редагувати",
                    null, null, StatusKind.CONFLICT);
        }
        if (!canEditOrDelete()) {
            return new OperationResult(false, "Редагування роботи заборонено поточним станом замовлення",
                    null, null, StatusKind.CONFLICT);
        }
        try {
            RepairTask replacement = new RepairTask(existing.getTaskId(), description, price,
                    existing.isAdditional());
            replacement.setApprovalStatus(existing.getApprovalStatus());
            replacement.setCompleted(existing.isCompleted());
            int index = tasks.indexOf(existing);
            tasks.set(index, replacement);
            recalculateEstimate();
            save();
            return new OperationResult(true, "Ремонтну роботу успішно оновлено",
                    replacement, null, StatusKind.SUCCESS);
        } catch (IllegalArgumentException exception) {
            return new OperationResult(false, exception.getMessage(), null, null, StatusKind.INVALID);
        } catch (RuntimeException exception) {
            return rollbackUpdate(existing, taskId);
        }
    }

    private OperationResult rollbackUpdate(RepairTask existing, String taskId) {
        RepairTask stored = findTask(taskId);
        if (stored != null) {
            int index = tasks.indexOf(stored);
            RepairTask replacement = new RepairTask(existing.getTaskId(), existing.getDescription(),
                    existing.getPrice(), existing.isAdditional());
            replacement.setApprovalStatus(existing.getApprovalStatus());
            replacement.setCompleted(existing.isCompleted());
            tasks.set(index, replacement);
            recalculateEstimate();
        }
        return new OperationResult(false, "Не вдалося зберегти ремонтну роботу",
                null, null, StatusKind.CONFLICT);
    }

    public OperationResult deleteTask(String taskId) {
        RepairTask existing = findTask(taskId);
        if (existing == null) {
            return new OperationResult(false, "Ремонтну роботу не знайдено",
                    null, null, StatusKind.NOT_FOUND);
        }
        if (existing.isCompleted()) {
            return new OperationResult(false, "Завершену ремонтну роботу не можна видалити",
                    null, null, StatusKind.CONFLICT);
        }
        if (!canEditOrDelete()) {
            return new OperationResult(false, "Видалення роботи заборонено поточним станом замовлення",
                    null, null, StatusKind.CONFLICT);
        }
        int index = tasks.indexOf(existing);
        tasks.remove(index);
        recalculateEstimate();
        try {
            save();
            return new OperationResult(true, "Ремонтну роботу успішно видалено",
                    existing, null, StatusKind.SUCCESS);
        } catch (RuntimeException exception) {
            tasks.add(index, existing);
            recalculateEstimate();
            return new OperationResult(false, "Не вдалося видалити ремонтну роботу",
                    null, null, StatusKind.CONFLICT);
        }
    }

    public RepairTask findTask(String taskId) {
        if (taskId == null) return null;
        for (RepairTask task : tasks) {
            if (taskId.equals(task.getTaskId())) return task;
        }
        return null;
    }

    private boolean canEditOrDelete() {
        return status != WorkOrderStatus.COMPLETED
                && status != WorkOrderStatus.APPOINTMENT_CANCELLED
                && status != WorkOrderStatus.CANCELLED;
    }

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
