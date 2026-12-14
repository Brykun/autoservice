package ua.autoservice;

import java.util.LinkedHashMap;
import java.util.Map;

public class AutoServiceWebView {
    public static class HttpResponse {
        private final int status;
        private final Map<String, Object> body;

        public HttpResponse(int status, Map<String, Object> body) {
            this.status = status;
            this.body = body;
        }

        public int getStatus() { return status; }
        public Map<String, Object> getBody() { return body; }
    }

    public HttpResponse forList(WorkOrder.OperationResult result) {
        return success(result, 200);
    }

    public HttpResponse forCreate(WorkOrder.OperationResult result) {
        return success(result, result.isOk() ? 201 : statusFor(result));
    }

    public HttpResponse forUpdate(WorkOrder.OperationResult result) {
        return success(result, result.isOk() ? 200 : statusFor(result));
    }

    public HttpResponse forDelete(WorkOrder.OperationResult result) {
        return success(result, result.isOk() ? 200 : statusFor(result));
    }

    private HttpResponse success(WorkOrder.OperationResult result, int status) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ok", result.isOk());
        body.put("message", result.getMessage());
        if (result.getTask() != null) {
            body.put("task", taskMap(result.getTask()));
        }
        if (result.getTasks() != null) {
            body.put("tasks", result.getTasks().stream().map(this::taskMap).toList());
        }
        return new HttpResponse(status, body);
    }

    private int statusFor(WorkOrder.OperationResult result) {
        if (result.getStatusKind() == WorkOrder.StatusKind.INVALID) return 400;
        if (result.getStatusKind() == WorkOrder.StatusKind.NOT_FOUND) return 404;
        if (result.getStatusKind() == WorkOrder.StatusKind.CONFLICT) return 409;
        return 200;
    }

    public Map<String, Object> taskMap(RepairTask task) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("taskId", task.getTaskId());
        map.put("description", task.getDescription());
        map.put("price", task.getPrice().toPlainString());
        map.put("additional", task.isAdditional());
        map.put("approvalStatus", task.getApprovalStatus().name());
        map.put("completed", task.isCompleted());
        return map;
    }
}
