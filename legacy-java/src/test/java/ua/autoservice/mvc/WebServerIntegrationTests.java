package ua.autoservice.mvc;

import com.google.inject.Guice;
import com.google.inject.Injector;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ua.autoservice.*;
import static org.junit.jupiter.api.Assertions.*;

class WebServerIntegrationTests {
    private final ObjectMapper mapper = new ObjectMapper();

    @TempDir
    Path tempDir;

    private Injector newInjector() {
        return Guice.createInjector(new AutoServiceModule(
                tempDir.resolve("autoservice.db")));
    }

    private JavalinWebServer startServer(Injector injector, int port) {
        WorkOrder order = injector.getInstance(WorkOrder.class);
        order.initialize();
        AutoServiceController controller =
                new AutoServiceController(order, new AutoServiceWebView());
        JavalinWebServer server = injector.getInstance(JavalinWebServer.class);
        server.start(controller, port);
        return server;
    }

    @Test
    void allFourRoutesReturnEndToEndJsonContracts() throws Exception {
        Injector injector = newInjector();
        JavalinWebServer server = startServer(injector, 0);
        int port = server.getApp().port();
        String base = "http://localhost:" + port + "/api/autoservice";

        try {
            HttpResponse<String> get = request("GET", base, null);
            assertEquals(200, get.statusCode());
            assertTrue(mapper.readTree(get.body()).get("tasks").isArray());

            HttpResponse<String> post = request("POST", base,
                    "{\"description\":\"Діагностика\",\"price\":\"125.125\",\"additional\":false}");
            assertEquals(201, post.statusCode());
            var postJson = mapper.readTree(post.body());
            assertTrue(postJson.get("ok").asBoolean());
            assertEquals("125.13", postJson.at("/task/price").asText());
            String taskId = postJson.at("/task/taskId").asText();

            HttpResponse<String> put = request("PUT", base + "/" + taskId,
                    "{\"description\":\"Повна діагностика\",\"price\":\"150.00\"}");
            assertEquals(200, put.statusCode());
            assertEquals(taskId, mapper.readTree(put.body()).at("/task/taskId").asText());

            HttpResponse<String> unknown = request("PUT", base + "/unknown",
                    "{\"description\":\"Невідома\",\"price\":\"10\"}");
            assertEquals(404, unknown.statusCode());
            assertFalse(mapper.readTree(unknown.body()).get("ok").asBoolean());

            HttpResponse<String> invalid = request("POST", base,
                    "{\"description\":\"\",\"price\":\"-1\",\"additional\":false}");
            assertEquals(400, invalid.statusCode());

            HttpResponse<String> invalidJson = request("POST", base, "{invalid");
            assertEquals(400, invalidJson.statusCode());
            assertFalse(mapper.readTree(invalidJson.body()).get("ok").asBoolean());

            HttpResponse<String> negativePrice = request("POST", base,
                    "{\"description\":\"Робота з від’ємною ціною\",\"price\":\"-1\",\"additional\":false}");
            assertEquals(400, negativePrice.statusCode());
            var negativePriceJson = mapper.readTree(negativePrice.body());
            assertFalse(negativePriceJson.get("ok").asBoolean());
            assertEquals("Ціна роботи не може бути від’ємною",
                    negativePriceJson.get("message").asText());

            HttpResponse<String> delete = request("DELETE", base + "/" + taskId, null);
            assertEquals(200, delete.statusCode());

            HttpResponse<String> additional = request("POST", base,
                    "{\"description\":\"Додаткова робота\",\"price\":\"20\",\"additional\":true}");
            assertEquals(201, additional.statusCode());
            assertTrue(mapper.readTree(additional.body()).at("/task/additional").asBoolean());
        } finally {
            server.stop();
        }
    }

    @Test
    void repairTaskAttributesSurviveANewInjectorRestart() {
        Injector first = newInjector();
        IWorkOrderRepository repository = first.getInstance(IWorkOrderRepository.class);
        WorkOrder order = first.getInstance(WorkOrder.class);
        RepairTask original = new RepairTask("Діагностика перезапуску",
                new BigDecimal("125.125"), false);
        original.setApprovalStatus(RepairTask.ApprovalStatus.APPROVED);
        original.setCompleted(true);
        order.restoreRepairTask(original);
        order.save();
        String taskId = original.getTaskId();

        Injector second = newInjector();
        IWorkOrderRepository restartedRepository = second.getInstance(IWorkOrderRepository.class);
        WorkOrder restarted = second.getInstance(WorkOrder.class);
        restarted.initialize();
        restarted.initialize();
        RepairTask restored = restarted.findTask(taskId);
        assertNotNull(restored);
        assertEquals(taskId, restored.getTaskId());
        assertEquals("Діагностика перезапуску", restored.getDescription());
        assertEquals(new BigDecimal("125.13"), restored.getPrice());
        assertFalse(restored.isAdditional());
        assertEquals(RepairTask.ApprovalStatus.APPROVED, restored.getApprovalStatus());
        assertTrue(restored.isCompleted());
        assertNotSame(repository, restartedRepository);
    }

    @Test
    void firstStartupDatabaseContainsNoRepairTasksOrSeedData() {
        Injector injector = newInjector();
        WorkOrder order = injector.getInstance(WorkOrder.class);
        assertTrue(order.getTasks().isEmpty());
        assertEquals(200, injector.getInstance(AutoServiceWebView.class)
                .forList(order.listTasks()).getStatus());
        assertTrue(order.listTasks().getTasks().isEmpty());
    }

    @Test
    void createsDatabaseDirectoryWhenMissing() {
        Path databasePath = tempDir.resolve("data").resolve("autoservice.db");
        assertFalse(Files.exists(databasePath.getParent()));

        Guice.createInjector(new AutoServiceModule(databasePath))
                .getInstance(IWorkOrderRepository.class);

        assertTrue(Files.isRegularFile(databasePath));
    }

    @Test
    void invalidUnknownAndForbiddenFailuresLeaveMemoryAndSqliteUnchanged() {
        Injector injector = newInjector();
        WorkOrder order = injector.getInstance(WorkOrder.class);
        IWorkOrderRepository repository = injector.getInstance(IWorkOrderRepository.class);

        WorkOrder.OperationResult created = order.createTask("Оригінал",
                new BigDecimal("10"), false);
        RepairTask task = created.getTask();
        String originalDescription = task.getDescription();

        assertEquals(WorkOrder.StatusKind.INVALID,
                order.updateTask(task.getTaskId(), "", new BigDecimal("20")).getStatusKind());
        assertEquals(WorkOrder.StatusKind.NOT_FOUND,
                order.updateTask("невідомий", "Нове", new BigDecimal("20")).getStatusKind());

        task.setCompleted(true);
        assertEquals(WorkOrder.StatusKind.CONFLICT,
                order.updateTask(task.getTaskId(), "Заборонене редагування",
                        new BigDecimal("30")).getStatusKind());
        assertEquals(originalDescription, order.findTask(task.getTaskId()).getDescription());

        repository.save(order);
        WorkOrder restored = repository.findById("WO-DEMO").orElseThrow();
        RepairTask stored = restored.findTask(task.getTaskId());
        assertNotNull(stored);
        assertEquals(originalDescription, stored.getDescription());
        assertTrue(stored.isCompleted());
    }

    @Test
    void staticUiShowsRequiredSuccessRefusalAndDeletePresentation() throws Exception {
        String html = Files.readString(Path.of("src/main/resources/public/index.html"));
        String script = Files.readString(Path.of("src/main/resources/public/script.js"));
        String css = Files.readString(Path.of("src/main/resources/public/style.css"));

        assertTrue(html.contains("task-form"));
        assertTrue(html.contains("<form id=\"task-form\" novalidate>"));
        assertFalse(html.contains("required"));
        assertFalse(html.contains("min=\""));
        assertFalse(html.contains("step=\""));
        assertTrue(html.contains("tasks"));
        assertTrue(script.contains("Змінити"));
        assertFalse(script.contains("Редагувати"));
        assertTrue(script.contains("await loadTasks(true)"));
        assertTrue(script.contains("confirm("));
        assertTrue(script.contains("method: \"DELETE\""));
        assertTrue(script.contains("class=\"delete\""));
        assertTrue(css.contains(".success"));
        assertTrue(css.contains(".refusal"));
        assertTrue(css.contains("button.delete"));
        assertTrue(css.contains("border"));
        assertFalse(css.contains("animation"));
        assertFalse(css.contains("transition"));
    }

    @Test
    void quickstartFlowPassesEmptyCrudAndRestartChecks() throws Exception {
        Injector first = newInjector();
        JavalinWebServer server = startServer(first, 0);
        int port = server.getApp().port();
        String base = "http://localhost:" + port + "/api/autoservice";

        try {
            HttpResponse<String> empty = request("GET", base, null);
            assertEquals(200, empty.statusCode());
            assertEquals(0, mapper.readTree(empty.body()).get("tasks").size());

            HttpResponse<String> created = request("POST", base,
                    "{\"description\":\"Швидка перевірка\",\"price\":\"42.125\",\"additional\":false}");
            assertEquals(201, created.statusCode());
            String taskId = mapper.readTree(created.body()).at("/task/taskId").asText();

            HttpResponse<String> updated = request("PUT", base + "/" + taskId,
                    "{\"description\":\"Швидка перевірка оновлена\",\"price\":\"50.00\"}");
            assertEquals(200, updated.statusCode());

            server.stop();
            Injector restarted = newInjector();
            WorkOrder persistedOrder = restarted.getInstance(WorkOrder.class);
            persistedOrder.initialize();
            RepairTask persistedTask = persistedOrder.findTask(taskId);
            assertNotNull(persistedTask);
            assertEquals(taskId, persistedTask.getTaskId());
            assertEquals("Швидка перевірка оновлена", persistedTask.getDescription());
            assertEquals(new BigDecimal("50.00"), persistedTask.getPrice());

            JavalinWebServer restartedServer = startServer(restarted, port);
            try {
                HttpResponse<String> persisted = request("GET", base, null);
                assertEquals(200, persisted.statusCode());
                assertEquals(1, mapper.readTree(persisted.body()).get("tasks").size());
                HttpResponse<String> deleted =
                        request("DELETE", base + "/" + taskId, null);
                assertEquals(200, deleted.statusCode());
            } finally {
                restartedServer.stop();
            }
            assertTrue(newInjector().getInstance(IWorkOrderRepository.class)
                    .findById("WO-DEMO").orElseThrow().getTasks().isEmpty());
        } finally {
            if (server.getApp().port() != 0) {
                server.stop();
            }
        }
    }

    private HttpResponse<String> request(String method, String url, String body) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .header("Accept", "application/json");
        if (body != null) {
            builder.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(body));
        } else {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        }
        return HttpClient.newHttpClient().send(builder.build(),
                HttpResponse.BodyHandlers.ofString());
    }
}
