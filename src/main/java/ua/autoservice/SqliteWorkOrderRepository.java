package ua.autoservice;

import com.google.inject.Inject;
import java.math.BigDecimal;
import java.sql.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class SqliteWorkOrderRepository implements IWorkOrderRepository {
    private final Connection connection;
    private boolean failNextRepairTaskInsert;

    @Inject
    public SqliteWorkOrderRepository(Connection connection) throws SQLException {
        this.connection = connection;
        connection.createStatement().execute("PRAGMA foreign_keys = ON");
        createSchema();
    }

    private void createSchema() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                CREATE TABLE IF NOT EXISTS work_orders (
                    order_id TEXT PRIMARY KEY,
                    status TEXT NOT NULL,
                    estimate_total TEXT NOT NULL,
                    additional_task_proposed INTEGER NOT NULL DEFAULT 0
                )
                """);
            statement.executeUpdate("""
                CREATE TABLE IF NOT EXISTS repair_tasks (
                    task_id TEXT PRIMARY KEY,
                    order_id TEXT NOT NULL,
                    description TEXT NOT NULL,
                    price_text TEXT NOT NULL,
                    additional INTEGER NOT NULL,
                    approval_status TEXT NOT NULL,
                    completed INTEGER NOT NULL,
                    FOREIGN KEY(order_id) REFERENCES work_orders(order_id) ON DELETE CASCADE
                )
                """);
            statement.executeUpdate("""
                CREATE TABLE IF NOT EXISTS spare_parts (
                    part_id TEXT PRIMARY KEY,
                    order_id TEXT NOT NULL,
                    name TEXT NOT NULL,
                    price_text TEXT NOT NULL,
                    quantity INTEGER NOT NULL CHECK(quantity > 0),
                    FOREIGN KEY(order_id) REFERENCES work_orders(order_id) ON DELETE CASCADE
                )
                """);
        }
    }

    @Override
    public void save(WorkOrder workOrder) {
        if (workOrder == null) throw new IllegalArgumentException("Замовлення не може бути порожнім");
        try {
            connection.setAutoCommit(false);
            try (PreparedStatement workStatement = connection.prepareStatement("""
                INSERT INTO work_orders(order_id, status, estimate_total, additional_task_proposed)
                VALUES (?, ?, ?, ?)
                ON CONFLICT(order_id) DO UPDATE SET
                    status = excluded.status,
                    estimate_total = excluded.estimate_total,
                    additional_task_proposed = excluded.additional_task_proposed
                """)) {
                workStatement.setString(1, workOrder.getOrderId());
                workStatement.setString(2, workOrder.getStatus().name());
                workStatement.setString(3, Estimate.normalizeMoney(workOrder.getEstimate().getTotal()).toPlainString());
                workStatement.setInt(4, workOrder.isAdditionalTaskProposed() ? 1 : 0);
                workStatement.executeUpdate();
            }
            upsertRepairTasks(workOrder);
            upsertSpareParts(workOrder);
            connection.commit();
        } catch (SQLException exception) {
            try {
                connection.rollback();
            } catch (SQLException rollbackException) {
                exception.addSuppressed(rollbackException);
            }
            throw new IllegalStateException("Не вдалося атомарно зберегти замовлення", exception);
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException ignored) {
                // З’єднання залишає за собою стан, якщо не вдалося відновити auto-commit.
            }
        }
    }

    private void upsertRepairTasks(WorkOrder workOrder) throws SQLException {
        if (failNextRepairTaskInsert) {
            failNextRepairTaskInsert = false;
            throw new SQLException("Примусова перевірка rollback");
        }
        Set<String> stableTaskIds = new HashSet<>();
        Map<String, Integer> occurrences = new HashMap<>();
        try (PreparedStatement statement = connection.prepareStatement("""
            INSERT INTO repair_tasks(task_id, order_id, description, price_text, additional,
                                     approval_status, completed)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(task_id) DO UPDATE SET
                order_id = excluded.order_id,
                description = excluded.description,
                price_text = excluded.price_text,
                additional = excluded.additional,
                approval_status = excluded.approval_status,
                completed = excluded.completed
            """)) {
            for (RepairTask task : workOrder.getTasks()) {
                String taskId = stableRepairTaskId(workOrder.getOrderId(), task, occurrences);
                stableTaskIds.add(taskId);
                statement.setString(1, taskId);
                statement.setString(2, workOrder.getOrderId());
                statement.setString(3, task.getDescription());
                statement.setString(4, Estimate.normalizeMoney(task.getPrice()).toPlainString());
                statement.setInt(5, task.isAdditional() ? 1 : 0);
                statement.setString(6, task.getApprovalStatus().name());
                statement.setInt(7, task.isCompleted() ? 1 : 0);
                statement.executeUpdate();
            }
        }
        deleteStaleRepairTasks(workOrder.getOrderId(), stableTaskIds);
    }

    private void upsertSpareParts(WorkOrder workOrder) throws SQLException {
        Set<String> stablePartIds = new HashSet<>();
        Map<String, Integer> occurrences = new HashMap<>();
        try (PreparedStatement statement = connection.prepareStatement("""
            INSERT INTO spare_parts(part_id, order_id, name, price_text, quantity)
            VALUES (?, ?, ?, ?, ?)
            ON CONFLICT(part_id) DO UPDATE SET
                order_id = excluded.order_id,
                name = excluded.name,
                price_text = excluded.price_text,
                quantity = excluded.quantity
            """)) {
            for (SparePart part : workOrder.getSpareParts()) {
                String partId = stableSparePartId(workOrder.getOrderId(), part, occurrences);
                stablePartIds.add(partId);
                statement.setString(1, partId);
                statement.setString(2, workOrder.getOrderId());
                statement.setString(3, part.getName());
                statement.setString(4, Estimate.normalizeMoney(part.getPrice()).toPlainString());
                statement.setInt(5, part.getQuantity());
                statement.executeUpdate();
            }
        }
        deleteStaleSpareParts(workOrder.getOrderId(), stablePartIds);
    }

    private void deleteStaleRepairTasks(String orderId, Set<String> stableTaskIds) throws SQLException {
        try (PreparedStatement select = connection.prepareStatement(
                     "SELECT task_id FROM repair_tasks WHERE order_id = ?");
             PreparedStatement delete = connection.prepareStatement(
                     "DELETE FROM repair_tasks WHERE task_id = ?")) {
            select.setString(1, orderId);
            try (ResultSet rows = select.executeQuery()) {
                while (rows.next()) {
                    String taskId = rows.getString("task_id");
                    if (!stableTaskIds.contains(taskId)) {
                        delete.setString(1, taskId);
                        delete.executeUpdate();
                    }
                }
            }
        }
    }

    private void deleteStaleSpareParts(String orderId, Set<String> stablePartIds) throws SQLException {
        try (PreparedStatement select = connection.prepareStatement(
                     "SELECT part_id FROM spare_parts WHERE order_id = ?");
             PreparedStatement delete = connection.prepareStatement(
                     "DELETE FROM spare_parts WHERE part_id = ?")) {
            select.setString(1, orderId);
            try (ResultSet rows = select.executeQuery()) {
                while (rows.next()) {
                    String partId = rows.getString("part_id");
                    if (!stablePartIds.contains(partId)) {
                        delete.setString(1, partId);
                        delete.executeUpdate();
                    }
                }
            }
        }
    }

    private static String stableRepairTaskId(String orderId, RepairTask task,
                                             Map<String, Integer> occurrences) {
        String baseKey = orderId + "\0" + task.getDescription() + "\0" + task.isAdditional()
                + "\0" + Estimate.normalizeMoney(task.getPrice()).toPlainString();
        int occurrence = occurrences.getOrDefault(baseKey, 0);
        occurrences.put(baseKey, occurrence + 1);
        String logicalKey = baseKey + "\0" + occurrence;
        return "RT-" + stableUuid(logicalKey);
    }

    private static String stableSparePartId(String orderId, SparePart part,
                                            Map<String, Integer> occurrences) {
        String baseKey = orderId + "\0" + part.getName() + "\0"
                + Estimate.normalizeMoney(part.getPrice()).toPlainString()
                + "\0" + part.getQuantity();
        int occurrence = occurrences.getOrDefault(baseKey, 0);
        occurrences.put(baseKey, occurrence + 1);
        String logicalKey = baseKey + "\0" + occurrence;
        return "SP-" + stableUuid(logicalKey);
    }

    private static String stableUuid(String logicalKey) {
        return UUID.nameUUIDFromBytes(logicalKey.getBytes(StandardCharsets.UTF_8)).toString();
    }

    @Override
    public Optional<WorkOrder> findById(String orderId) {
        return findAll().stream().filter(order -> order.getOrderId().equals(orderId)).findFirst();
    }

    @Override
    public List<WorkOrder> findAll() {
        List<WorkOrder> result = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT order_id, status, estimate_total, additional_task_proposed FROM work_orders ORDER BY order_id");
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                WorkOrder order = new WorkOrder(this);
                order.setOrderId(rows.getString("order_id"));
                order.restoreStatus(WorkOrderStatus.valueOf(rows.getString("status")));
                order.setAdditionalTaskProposed(rows.getInt("additional_task_proposed") == 1);
                loadRepairTasks(order);
                loadSpareParts(order);
                result.add(order);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося прочитати замовлення з SQLite", exception);
        }
        return result;
    }

    private void loadRepairTasks(WorkOrder order) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT description, price_text, additional, approval_status, completed FROM repair_tasks WHERE order_id = ? ORDER BY task_id");
             ) {
            statement.setString(1, order.getOrderId());
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    RepairTask task = new RepairTask(
                            rows.getString("description"),
                            new BigDecimal(rows.getString("price_text")),
                            rows.getInt("additional") == 1);
                    task.setApprovalStatus(RepairTask.ApprovalStatus.valueOf(rows.getString("approval_status")));
                    task.setCompleted(rows.getInt("completed") == 1);
                    order.restoreRepairTask(task);
                }
            }
        }
    }

    private void loadSpareParts(WorkOrder order) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT name, price_text, quantity FROM spare_parts WHERE order_id = ? ORDER BY part_id")) {
            statement.setString(1, order.getOrderId());
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    order.restoreSparePart(new SparePart(
                            rows.getString("name"),
                            new BigDecimal(rows.getString("price_text")),
                            rows.getInt("quantity")));
                }
            }
        }
    }

    public static void enableForeignKeys(Connection connection) throws SQLException {
        connection.createStatement().execute("PRAGMA foreign_keys = ON");
    }

    void failNextRepairTaskInsert() {
        failNextRepairTaskInsert = true;
    }
}
