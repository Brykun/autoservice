package ua.autoservice;

import com.google.inject.Guice;
import com.google.inject.Injector;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WorkOrderRepositoryTests {
    private Injector injector;
    private IWorkOrderRepository repository;

    @BeforeEach
    void setUp() throws Exception {
        Files.deleteIfExists(Path.of("target/autoservice.db"));
        Files.deleteIfExists(Path.of("target/autoservice.html"));
        injector = Guice.createInjector(new AutoServiceModule());
        repository = injector.getInstance(IWorkOrderRepository.class);
    }

    @Test
    void usesConstructorInjectionAndGuiceBinding() throws Exception {
        WorkOrder order = injector.getInstance(WorkOrder.class);
        Field repositoryField = WorkOrder.class.getDeclaredField("repository");
        assertTrue(java.lang.reflect.Modifier.isFinal(repositoryField.getModifiers()));
        assertNotNull(java.util.Arrays.stream(WorkOrder.class.getConstructors())
                .filter(constructor -> java.lang.reflect.Modifier.isPublic(constructor.getModifiers()))
                .filter(constructor -> constructor.isAnnotationPresent(com.google.inject.Inject.class))
                .findFirst().orElse(null));
        assertFalse(java.util.Arrays.stream(WorkOrder.class.getConstructors())
                .anyMatch(constructor -> java.lang.reflect.Modifier.isPublic(constructor.getModifiers())
                        && constructor.getParameterCount() == 1
                        && constructor.getParameterTypes()[0] == String.class));
        assertNotNull(injector.getInstance(IWorkOrderRepository.class));
        assertInstanceOf(SqliteWorkOrderRepository.class, repository);
        assertNotNull(order);
    }

    @Test
    void repeatedSaveRemovesStaleCompositionRows() {
        WorkOrder initial = injector.getInstance(WorkOrder.class);
        initial.setOrderId("WO-RECONCILE");
        initial.restoreRepairTask(new RepairTask("Стара робота", new BigDecimal("10"), false));
        initial.restoreRepairTask(new RepairTask("Актуальна робота", new BigDecimal("20"), false));
        initial.restoreSparePart(new SparePart("Стара запчастина", new BigDecimal("5"), 1));
        initial.restoreSparePart(new SparePart("Актуальна запчастина", new BigDecimal("7"), 1));
        initial.save();

        WorkOrder replacement = injector.getInstance(WorkOrder.class);
        replacement.setOrderId("WO-RECONCILE");
        replacement.restoreRepairTask(new RepairTask("Актуальна робота", new BigDecimal("20"), false));
        replacement.restoreSparePart(new SparePart("Актуальна запчастина", new BigDecimal("7"), 1));
        replacement.save();

        WorkOrder stored = repository.findById("WO-RECONCILE").orElseThrow();
        assertEquals(1, stored.getTasks().size());
        assertEquals("Актуальна робота", stored.getTasks().get(0).getDescription());
        assertEquals(1, stored.getSpareParts().size());
        assertEquals("Актуальна запчастина", stored.getSpareParts().get(0).getName());
    }

    @Test
    void demoEstimateIsConsistentInMemorySqliteAndHtml() throws Exception {
        WorkOrder order = injector.getInstance(WorkOrder.class);
        order.setOrderId("WO-DEMO-001");
        order.restoreStatus(WorkOrderStatus.COMPLETED);

        RepairTask diagnosis = new RepairTask("Діагностика та огляд", new BigDecimal("500"), false);
        diagnosis.setCompleted(true);
        order.restoreRepairTask(diagnosis);

        RepairTask brakePads = new RepairTask("Заміна гальмівної колодки",
                new BigDecimal("1200"), true);
        brakePads.setApprovalStatus(RepairTask.ApprovalStatus.APPROVED);
        brakePads.setCompleted(true);
        order.restoreRepairTask(brakePads);
        order.restoreSparePart(new SparePart("Гальмівна колодка",
                new BigDecimal("750"), 2));
        order.save();

        assertEquals(new BigDecimal("3200.00"), order.getEstimate().getTotal());

        WorkOrder stored = repository.findById("WO-DEMO-001").orElseThrow();
        assertEquals(new BigDecimal("3200.00"), stored.getEstimate().getTotal());
        assertEquals(2, stored.getTasks().size());

        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:target/autoservice.db");
             ResultSet rows = connection.prepareStatement(
                     "SELECT estimate_total FROM work_orders WHERE order_id = 'WO-DEMO-001'")
                     .executeQuery()) {
            assertTrue(rows.next());
            assertEquals("3200.00", rows.getString("estimate_total"));
        }

        new HtmlReportWriter(repository).write(Path.of("target/autoservice.html"));
        String html = Files.readString(Path.of("target/autoservice.html"), StandardCharsets.UTF_8);
        assertTrue(html.contains("WO-DEMO-001"));
        assertTrue(html.contains("Кошторис: 3200.00 UAH"));
    }

    @Test
    void stableIdsPreserveSeparateLegitimateRepairTasks() {
        WorkOrder order = injector.getInstance(WorkOrder.class);
        order.setOrderId("WO-DISTINCT-TASKS");
        order.restoreRepairTask(new RepairTask("Діагностична перевірка",
                new BigDecimal("500"), false));
        order.restoreRepairTask(new RepairTask("Діагностична перевірка",
                new BigDecimal("700"), false));
        order.restoreRepairTask(new RepairTask("Діагностична перевірка",
                new BigDecimal("500"), false));
        order.save();
        order.save();

        WorkOrder stored = repository.findById("WO-DISTINCT-TASKS").orElseThrow();
        assertEquals(3, stored.getTasks().size());
        assertEquals(new BigDecimal("1700.00"), stored.getEstimate().getTotal());
    }

    @Test
    void savesAndReadsFullRepairTaskComposition() {
        WorkOrder order = injector.getInstance(WorkOrder.class);
        order.setOrderId("WO-TEST-001");
        order.restoreStatus(WorkOrderStatus.ESTIMATE_PREPARED);
        RepairTask task = new RepairTask("Діагностика", new BigDecimal("125.125"), false);
        task.setCompleted(true);
        order.restoreRepairTask(task);
        order.restoreSparePart(new SparePart("Фільтр", new BigDecimal("25.5"), 2));
        order.save();

        Optional<WorkOrder> stored = repository.findById("WO-TEST-001");
        assertTrue(stored.isPresent());
        assertEquals(WorkOrderStatus.ESTIMATE_PREPARED, stored.get().getStatus());
        assertEquals(1, stored.get().getTasks().size());
        RepairTask storedTask = stored.get().getTasks().get(0);
        assertEquals("Діагностика", storedTask.getDescription());
        assertEquals(new BigDecimal("125.13"), storedTask.getPrice());
        assertFalse(storedTask.isAdditional());
        assertEquals(RepairTask.ApprovalStatus.PENDING, storedTask.getApprovalStatus());
        assertTrue(storedTask.isCompleted());
        assertEquals(new BigDecimal("176.13"), stored.get().getEstimate().getTotal());
    }

    @Test
    void repeatedSaveDoesNotDuplicateRows() {
        WorkOrder order = injector.getInstance(WorkOrder.class);
        order.setOrderId("WO-IDEMPOTENT");
        order.restoreRepairTask(new RepairTask("Робота", new BigDecimal("10"), false));
        order.save();
        order.save();

        assertEquals(1, repository.findAll().stream()
                .filter(item -> item.getOrderId().equals("WO-IDEMPOTENT")).count());
        assertEquals(1, repository.findById("WO-IDEMPOTENT").orElseThrow().getTasks().size());
    }

    @Test
    void forcedRepairTaskErrorRollsBackWholeComposition() {
        SqliteWorkOrderRepository sqlite = (SqliteWorkOrderRepository) repository;
        sqlite.failNextRepairTaskInsert();
        WorkOrder order = injector.getInstance(WorkOrder.class);
        order.setOrderId("WO-ROLLBACK");
        order.restoreRepairTask(new RepairTask("Робота для rollback", BigDecimal.ONE, false));

        assertThrows(IllegalStateException.class, order::save);
        assertTrue(repository.findById("WO-ROLLBACK").isEmpty());
    }

    @Test
    void htmlMatchesRepositoryData() throws Exception {
        WorkOrder order = injector.getInstance(WorkOrder.class);
        order.setOrderId("WO-HTML");
        order.restoreStatus(WorkOrderStatus.COMPLETED);
        order.restoreRepairTask(new RepairTask("Робота HTML", new BigDecimal("42.50"), false));
        order.save();

        new HtmlReportWriter(repository).write(Path.of("target/autoservice.html"));
        String html = Files.readString(Path.of("target/autoservice.html"), StandardCharsets.UTF_8);
        assertTrue(html.contains("WO-HTML"));
        assertTrue(html.contains("COMPLETED"));
        assertTrue(html.contains("Робота HTML"));
        assertTrue(html.contains("42.50"));
    }

    @Test
    void moneyRulesUseScaleTwoWithoutBinaryFloatingPoint() {
        assertEquals(new BigDecimal("125.13"),
                Estimate.normalizeMoney(new BigDecimal("125.125")));
        assertThrows(IllegalArgumentException.class,
                () -> new RepairTask("Від’ємна", new BigDecimal("-0.01"), false));
        assertThrows(IllegalArgumentException.class,
                () -> new SparePart("Фільтр", new BigDecimal("10"), 0));
        assertEquals(new BigDecimal("0.00"),
                Estimate.normalizeMoney(new SparePart("Нуль", BigDecimal.ZERO, 1).getPartPrice()));
    }
}
