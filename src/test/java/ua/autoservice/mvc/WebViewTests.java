package ua.autoservice.mvc;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import ua.autoservice.*;
import static org.junit.jupiter.api.Assertions.*;

class WebViewTests {
    private final AutoServiceWebView view = new AutoServiceWebView();

    @Test
    void mapsSuccessAndFailureKindsToHttpStatuses() {
        RepairTask task = new RepairTask("Робота", new BigDecimal("10"));
        assertEquals(201, view.forCreate(new WorkOrder.OperationResult(true, "Успіх",
                task, null, WorkOrder.StatusKind.SUCCESS_CREATED)).getStatus());
        assertEquals(200, view.forUpdate(new WorkOrder.OperationResult(true, "Успіх",
                task, null, WorkOrder.StatusKind.SUCCESS)).getStatus());
        assertEquals(400, view.forUpdate(new WorkOrder.OperationResult(false, "Помилка",
                null, null, WorkOrder.StatusKind.INVALID)).getStatus());
        assertEquals(404, view.forDelete(new WorkOrder.OperationResult(false, "Немає",
                null, null, WorkOrder.StatusKind.NOT_FOUND)).getStatus());
        assertEquals(409, view.forDelete(new WorkOrder.OperationResult(false, "Заборонено",
                null, null, WorkOrder.StatusKind.CONFLICT)).getStatus());
    }

    @Test
    void usesUkrainianResponseFieldsAndAllTaskAttributes() {
        RepairTask task = new RepairTask("Діагностика", new BigDecimal("125.125"));
        var response = view.forCreate(new WorkOrder.OperationResult(true, "Успішно",
                task, null, WorkOrder.StatusKind.SUCCESS_CREATED)).getBody();
        assertEquals(true, response.get("ok"));
        assertEquals("Успішно", response.get("message"));
        assertEquals("125.13", ((java.util.Map<?, ?>) response.get("task")).get("price"));
    }
}
