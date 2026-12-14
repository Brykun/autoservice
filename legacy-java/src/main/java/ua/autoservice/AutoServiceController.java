package ua.autoservice;

import java.math.BigDecimal;
import java.util.Map;

public class AutoServiceController {
    private final WorkOrder workOrder;
    private final AutoServiceWebView view;

    public AutoServiceController(WorkOrder workOrder, AutoServiceWebView view) {
        this.workOrder = workOrder;
        this.view = view;
    }

    public AutoServiceWebView.HttpResponse list() {
        return view.forList(workOrder.listTasks());
    }

    public AutoServiceWebView.HttpResponse create(Map<String, Object> body) {
        try {
            String description = body == null ? null : objectString(body.get("description"));
            BigDecimal price = body == null ? null : parsePrice(body.get("price"));
            boolean additional = body != null && parseBoolean(body.get("additional"));
            RepairTask task = new RepairTask(description, price, additional);
            return view.forCreate(workOrder.createTask(task));
        } catch (IllegalArgumentException exception) {
            return view.forCreate(invalidResult(exception.getMessage()));
        }
    }

    public AutoServiceWebView.HttpResponse update(String taskId, Map<String, Object> body) {
        try {
            String description = body == null ? null : objectString(body.get("description"));
            BigDecimal price = body == null ? null : parsePrice(body.get("price"));
            RepairTask task = new RepairTask(description, price);
            return view.forUpdate(workOrder.updateTask(taskId, task));
        } catch (IllegalArgumentException exception) {
            return view.forUpdate(invalidResult(exception.getMessage()));
        }
    }

    public AutoServiceWebView.HttpResponse delete(String taskId) {
        return view.forDelete(workOrder.deleteTask(taskId));
    }

    public AutoServiceWebView.HttpResponse invalidRequest(String message) {
        return view.forCreate(invalidResult(message));
    }

    private static WorkOrder.OperationResult invalidResult(String message) {
        return new WorkOrder.OperationResult(false, message, null, null,
                WorkOrder.StatusKind.INVALID);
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
