package ua.autoservice;

import com.google.inject.Inject;
import java.math.BigDecimal;
import java.util.Map;

public class AutoServiceController {
    private final WorkOrder workOrder;

    public AutoServiceController(WorkOrder workOrder) {
        this.workOrder = workOrder;
    }

    @Inject
    public AutoServiceController(WorkOrder workOrder, IWorkOrderRepository repository) {
        this.workOrder = workOrder;
        repository.findById("WO-DEMO").ifPresent(stored -> {
            workOrder.restoreStatus(stored.getStatus());
            workOrder.setAdditionalTaskProposed(stored.isAdditionalTaskProposed());
            for (RepairTask task : stored.getTasks()) {
                workOrder.restoreRepairTask(task);
            }
        });
    }

    public WorkOrder.OperationResult list() {
        return workOrder.listTasks();
    }

    public WorkOrder.OperationResult create(Map<String, Object> body) {
        try {
            String description = body == null ? null : objectString(body.get("description"));
            BigDecimal price = body == null ? null : parsePrice(body.get("price"));
            boolean additional = body != null && parseBoolean(body.get("additional"));
            return workOrder.createTask(description, price, additional);
        } catch (IllegalArgumentException exception) {
            return new WorkOrder.OperationResult(false, exception.getMessage(), null, null,
                    WorkOrder.StatusKind.INVALID);
        }
    }

    public WorkOrder.OperationResult update(String taskId, Map<String, Object> body) {
        try {
            String description = body == null ? null : objectString(body.get("description"));
            BigDecimal price = body == null ? null : parsePrice(body.get("price"));
            return workOrder.updateTask(taskId, description, price);
        } catch (IllegalArgumentException exception) {
            return new WorkOrder.OperationResult(false, exception.getMessage(), null, null,
                    WorkOrder.StatusKind.INVALID);
        }
    }

    public WorkOrder.OperationResult delete(String taskId) {
        return workOrder.deleteTask(taskId);
    }

    private static String objectString(Object value) {
        return value == null ? null : value.toString();
    }

    private static BigDecimal parsePrice(Object value) {
        if (value == null || value.toString().trim().isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(value.toString().trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Некоректна ціна роботи");
        }
    }

    private static boolean parseBoolean(Object value) {
        if (value == null) return false;
        if (value instanceof Boolean) return (Boolean) value;
        if ("true".equalsIgnoreCase(value.toString())) return true;
        if ("false".equalsIgnoreCase(value.toString()) || value.toString().isEmpty()) return false;
        throw new IllegalArgumentException("Некоректне значення прапорця додаткової роботи");
    }
}
