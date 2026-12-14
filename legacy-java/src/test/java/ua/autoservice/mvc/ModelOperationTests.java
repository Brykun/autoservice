package ua.autoservice.mvc;

import com.google.inject.Guice;
import java.math.BigDecimal;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ua.autoservice.*;
import static org.junit.jupiter.api.Assertions.*;

class ModelOperationTests {
    @TempDir
    Path tempDir;
    private WorkOrder order;

    @BeforeEach
    void setUp() {
        order = Guice.createInjector(new AutoServiceModule(
                tempDir.resolve("autoservice.db"))).getInstance(WorkOrder.class);
    }

    @Test
    void createsUpdatesAndDeletesWithoutChangingTaskId() {
        WorkOrder.OperationResult created = order.createTask("Діагностика",
                new BigDecimal("125.125"), false);
        assertTrue(created.isOk());
        String taskId = created.getTask().getTaskId();
        assertEquals(new BigDecimal("125.13"), created.getTask().getPrice());

        WorkOrder.OperationResult updated = order.updateTask(taskId, "Нова діагностика",
                new BigDecimal("150"));
        assertTrue(updated.isOk());
        assertEquals(taskId, updated.getTask().getTaskId());

        assertTrue(order.deleteTask(taskId).isOk());
        assertTrue(order.getTasks().isEmpty());
    }

    @Test
    void invalidAndForbiddenOperationsDoNotMutate() {
        assertEquals(WorkOrder.StatusKind.INVALID,
                order.createTask("", new BigDecimal("10"), false).getStatusKind());
        assertTrue(order.getTasks().isEmpty());

        WorkOrder.OperationResult created = order.createTask("Робота",
                new BigDecimal("10"), false);
        RepairTask task = created.getTask();
        task.setCompleted(true);
        assertEquals(WorkOrder.StatusKind.CONFLICT,
                order.updateTask(task.getTaskId(), "Зміна", new BigDecimal("20")).getStatusKind());
        assertEquals("Робота", order.findTask(task.getTaskId()).getDescription());
    }
}
