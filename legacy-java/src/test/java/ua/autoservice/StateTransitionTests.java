package ua.autoservice;

import com.google.inject.Guice;
import com.google.inject.Injector;
import java.math.BigDecimal;
import java.util.EnumSet;
import java.lang.reflect.Method;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class StateTransitionTests {
    private static int assertions;
    private static Injector injector;

    @Test
    void runBaseline719Checks(@TempDir Path tempDir) {
        assertions = 0;
        injector = Guice.createInjector(new AutoServiceModule(
                tempDir.resolve("autoservice.db")));
        main(new String[0]);
        assertEquals(719, assertions, "Оригінальні перевірки ПР2 мають залишитися повними");
    }

    private static void check(boolean condition, String message) {
        assertions++;
        if (!condition) throw new AssertionError(message);
    }

    private static WorkOrder createOrder(WorkOrderStatus status) {
        WorkOrder order = injector.getInstance(WorkOrder.class);
        order.setOrderId("TEST");
        if (status == WorkOrderStatus.APPOINTMENT_REQUESTED) {
            order.restoreStatus(WorkOrderStatus.APPOINTMENT_REQUESTED);
            return order;
        }
        order.restoreStatus(WorkOrderStatus.APPOINTMENT_REQUESTED);
        if (status == WorkOrderStatus.APPOINTMENT_CANCELLED) {
            order.cancel();
            return order;
        }
        if (status == WorkOrderStatus.CANCELLED) {
            order.tryTransition(WorkOrderStatus.APPOINTMENT_CONFIRMED, "тест підтвердження");
            order.tryTransition(WorkOrderStatus.DIAGNOSTICS, "тест приймання");
            order.cancel();
            return order;
        }

        if (status == WorkOrderStatus.APPOINTMENT_CONFIRMED
                || isAfter(status)) {
            check(order.tryTransition(WorkOrderStatus.APPOINTMENT_CONFIRMED, "тест підтвердження"),
                    "Не вдалося отримати стан APPOINTMENT_CONFIRMED");
        }
        if (status == WorkOrderStatus.APPOINTMENT_CONFIRMED) return order;

        if (isAfter(status)) {
            check(order.tryTransition(WorkOrderStatus.DIAGNOSTICS, "тест приймання"),
                    "Не вдалося отримати стан DIAGNOSTICS");
        }
        if (status == WorkOrderStatus.DIAGNOSTICS) return order;

        if (status == WorkOrderStatus.ESTIMATE_PREPARED
                || status == WorkOrderStatus.APPROVAL_PENDING
                || status == WorkOrderStatus.APPROVED
                || status == WorkOrderStatus.REJECTED
                || status == WorkOrderStatus.DEADLINE_EXPIRED
                || status == WorkOrderStatus.WORK_IN_PROGRESS
                || status == WorkOrderStatus.UNFINISHED
                || status == WorkOrderStatus.COMPLETED
                || status == WorkOrderStatus.CANCELLED) {
            check(order.tryTransition(WorkOrderStatus.ESTIMATE_PREPARED, "тест кошторису"),
                    "Не вдалося отримати стан ESTIMATE_PREPARED");
        }
        if (status == WorkOrderStatus.ESTIMATE_PREPARED
                || status == WorkOrderStatus.CANCELLED) return order;

        if (status == WorkOrderStatus.APPROVAL_PENDING) {
            RepairTask task = new RepairTask("Додаткова робота", new BigDecimal("100"), true);
            order.proposeAdditionalTask(task);
            return order;
        }
        if (status == WorkOrderStatus.APPROVED
                || status == WorkOrderStatus.REJECTED
                || status == WorkOrderStatus.DEADLINE_EXPIRED
                || status == WorkOrderStatus.WORK_IN_PROGRESS
                || status == WorkOrderStatus.UNFINISHED
                || status == WorkOrderStatus.COMPLETED) {
            RepairTask task = new RepairTask("Додаткова робота", new BigDecimal("100"), true);
            order.proposeAdditionalTask(task);
            if (status == WorkOrderStatus.APPROVED) {
                task.approve();
                order.tryTransition(WorkOrderStatus.APPROVED, "тест погодження");
                if (status == WorkOrderStatus.APPROVED) return order;
            } else if (status == WorkOrderStatus.REJECTED) {
                task.reject();
                order.tryTransition(WorkOrderStatus.REJECTED, "тест відхилення");
                return order;
            } else if (status == WorkOrderStatus.DEADLINE_EXPIRED) {
                task.expireDeadline();
                order.tryTransition(WorkOrderStatus.DEADLINE_EXPIRED, "тест дедлайну");
                return order;
            } else if (status == WorkOrderStatus.WORK_IN_PROGRESS
                    || status == WorkOrderStatus.UNFINISHED
                    || status == WorkOrderStatus.COMPLETED) {
                task.approve();
                order.tryTransition(WorkOrderStatus.APPROVED, "тест погодження");
                task.setCompleted(true);
                order.tryTransition(WorkOrderStatus.WORK_IN_PROGRESS, "тест виконання");
            }
        }
        if (status == WorkOrderStatus.WORK_IN_PROGRESS
                || status == WorkOrderStatus.UNFINISHED
                || status == WorkOrderStatus.COMPLETED) {
            if (order.getStatus() != WorkOrderStatus.WORK_IN_PROGRESS) {
                for (RepairTask task : order.getTasks()) {
                    if (task.isAdditional()
                            && task.getApprovalStatus() == RepairTask.ApprovalStatus.APPROVED) {
                        task.setCompleted(true);
                    }
                }
                if (order.getStatus() == WorkOrderStatus.APPROVED
                        || order.getStatus() == WorkOrderStatus.REJECTED
                        || order.getStatus() == WorkOrderStatus.DEADLINE_EXPIRED) {
                    order.tryTransition(WorkOrderStatus.WORK_IN_PROGRESS, "тест виконання");
                } else {
                    order.tryTransition(WorkOrderStatus.WORK_IN_PROGRESS, "тест виконання");
                }
            }
        }
        if (status == WorkOrderStatus.UNFINISHED) {
            order.tryTransition(WorkOrderStatus.UNFINISHED, "тест призупинення");
        }
        if (status == WorkOrderStatus.COMPLETED) {
            if (order.getStatus() != WorkOrderStatus.WORK_IN_PROGRESS) {
                order.tryTransition(WorkOrderStatus.WORK_IN_PROGRESS, "тест виконання");
            }
            for (RepairTask task : order.getTasks()) task.setCompleted(true);
            order.tryTransition(WorkOrderStatus.COMPLETED, "тест завершення");
        }
        return order;
    }

    private static boolean isAfter(WorkOrderStatus status) {
        return status != WorkOrderStatus.APPOINTMENT_REQUESTED
                && status != WorkOrderStatus.APPOINTMENT_CONFIRMED;
    }

    public static void main(String[] args) {
        EnumSet<WorkOrderStatus> statuses = EnumSet.allOf(WorkOrderStatus.class);
        for (WorkOrderStatus from : statuses) {
            for (WorkOrderStatus to : statuses) {
                WorkOrder order = createOrder(from);
                String before = snapshot(order);
                boolean result = order.tryTransition(to, "матриця");
                boolean shouldPass = isAllowed(from, to);
                if (shouldPass) {
                    check(result, "Дозволений перехід відхилено: " + from + " → " + to);
                } else {
                    check(!result, "Заборонений перехід дозволено: " + from + " → " + to);
                    check(before.equals(snapshot(order)),
                            "Відмова змінює дані: " + from + " → " + to);
                }
            }
        }

        Receptionist receptionist = new Receptionist("Олена", "REC-001", injector);
        Car car1 = new Car("TestMake", "TestModel", "DEMO-001");
        CarOwner owner = new CarOwner("Іван", "OWN-001", car1);
        Appointment valid = new Appointment(owner, car1, "Діагностика", "10:00");
        check(receptionist.confirmAppointment(valid), "Повний запис не підтверджено");
        check(!receptionist.confirmAppointment(valid), "Зайнятий слот не відхилено");
        Appointment mismatchedAppointment = new Appointment(owner, car1, "Діагностика", "10:00");
        check(receptionist.createWorkOrder(mismatchedAppointment) == null,
                "Створено замовлення для запису, який не належить підтвердженому слоту");
        check(receptionist.createWorkOrder(valid) != null,
                "Не створено замовлення для підтвердженого запису");
        Appointment unconfirmedAppointment = new Appointment(owner,
                new Car("TestMake", "TestModel", "DEMO-003"), "Діагностика", "12:00");
        check(receptionist.createWorkOrder(unconfirmedAppointment) == null,
                "Створено замовлення для непідтвердженого запису");
        WorkOrder releasedOrder = receptionist.createWorkOrder(valid);
        receptionist.cancelAppointment(releasedOrder, valid.getDesiredTime());
        check(receptionist.confirmAppointment(valid), "Слот не звільнився після скасування");
        try {
            new Car("TestMake", "TestModel", "REAL-123");
            throw new AssertionError("Некоректний номер автомобіля прийнято");
        } catch (IllegalArgumentException expected) {
            assertions++;
        }

        check(!receptionist.confirmAppointment(
                new Appointment(owner, car1, "", "11:00")),
                "Неповний запис підтверджено");

        try {
            new SparePart("Фільтр", new BigDecimal("-1"), 1);
            throw new AssertionError("Від’ємна ціна запчастини прийнята");
        } catch (IllegalArgumentException expected) {
            assertions++;
        }

        try {
            new SparePart("Фільтр", new BigDecimal("10"), 0);
            throw new AssertionError("Некоректна кількість запчастини прийнята");
        } catch (IllegalArgumentException expected) {
            assertions++;
        }

        WorkOrder supplyOrder = receptionist.createWorkOrder(valid);
        Mechanic unavailableMechanic = new Mechanic("Максим", "MECH-001",
                new PartsSupplyService(false));
        SparePart unavailablePart = new SparePart("Фільтр", new BigDecimal("25"), 1);
        String supplyBefore = snapshot(supplyOrder);
        check(!unavailableMechanic.registerSparePart(supplyOrder, unavailablePart),
                "Недоступне постачання дозволено");
        check(supplyBefore.equals(snapshot(supplyOrder)),
                "Відмова постачання змінює стан або кошторис");

        WorkOrder completedOrder = createOrder(WorkOrderStatus.COMPLETED);
        String completedBefore = snapshot(completedOrder);
        check(!completedOrder.resume(), "Відновлення завершеного ремонту дозволено");
        check(!completedOrder.addTask(new RepairTask("Заборонена робота", BigDecimal.ZERO)),
                "Додавання роботи до завершеного замовлення дозволено");
        check(!completedOrder.addSparePart(new SparePart("Заборонена частина",
                        BigDecimal.ZERO, 1)),
                "Додавання запчастини до завершеного замовлення дозволено");
        check(completedBefore.equals(snapshot(completedOrder)),
                "Відмови у завершеному замовленні змінюють пов'язані дані");

        WorkOrder cancelledOrder = createOrder(WorkOrderStatus.CANCELLED);
        String cancelledBefore = snapshot(cancelledOrder);
        check(!cancelledOrder.resume(), "Відновлення скасованого ремонту дозволено");
        check(!cancelledOrder.addTask(new RepairTask("Заборонена робота", BigDecimal.ZERO)),
                "Додавання роботи до скасованого замовлення дозволено");
        check(!cancelledOrder.addSparePart(new SparePart("Заборонена частина",
                        BigDecimal.ZERO, 1)),
                "Додавання запчастини до скасованого замовлення дозволено");
        check(cancelledBefore.equals(snapshot(cancelledOrder)),
                "Відмови у скасованому замовленні змінюють пов'язані дані");

        WorkOrder unfinishedOrder = createOrder(WorkOrderStatus.UNFINISHED);
        String unfinishedBefore = snapshot(unfinishedOrder);
        check(unfinishedOrder.resume(), "Відновлення з UNFINISHED відхилено");
        check(unfinishedOrder.getStatus() == WorkOrderStatus.WORK_IN_PROGRESS,
                "Відновлення не повертає стан у WORK_IN_PROGRESS");

        WorkOrder inProgressOrder = createOrder(WorkOrderStatus.WORK_IN_PROGRESS);
        String inProgressBefore = snapshot(inProgressOrder);
        check(!inProgressOrder.resume(), "Відновлення поза UNFINISHED дозволено");
        check(inProgressBefore.equals(snapshot(inProgressOrder)),
                "Відмова відновлення поза UNFINISHED змінює дані");

        RepairTask additionalBypass = new RepairTask("Обхідна пропозиція", BigDecimal.ONE, true);
        WorkOrder estimateOrder = createOrder(WorkOrderStatus.ESTIMATE_PREPARED);
        String estimateBefore = snapshot(estimateOrder);
        check(!estimateOrder.addTask(additionalBypass),
                "addTask дозволив додаткову роботу без погодження");
        check(estimateBefore.equals(snapshot(estimateOrder)),
                "Обхід addTask змінив кошторис або пов'язані дані");
        check(estimateOrder.proposeAdditionalTask(additionalBypass),
                "Коректна пропозиція додаткової роботи відхилена");
        String proposedBefore = snapshot(estimateOrder);
        check(!estimateOrder.proposeAdditionalTask(
                        new RepairTask("Повторна пропозиція", BigDecimal.ONE, true)),
                "Повторна пропозиція додаткової роботи дозволена");
        check(proposedBefore.equals(snapshot(estimateOrder)),
                "Повторна пропозиція змінила пов'язані дані");

        Mechanic completedMechanic = new Mechanic("Максим", "MECH-002",
                new PartsSupplyService(true));
        String completedSupplyBefore = snapshot(completedOrder);
        check(!completedMechanic.registerSparePart(completedOrder,
                        new SparePart("Частина для відмови", BigDecimal.ONE, 1)),
                "Постачання запчастини дозволено для завершеного замовлення");
        check(completedSupplyBefore.equals(snapshot(completedOrder)),
                "Постачання завершеного замовлення змінило пов'язані дані");

        try {
            boolean hasOverloadedMethod = false;
            int overloadCount = 0;
            for (Method method : Estimate.class.getDeclaredMethods()) {
                if (method.getName().equals("calculateTotal")) {
                    overloadCount++;
                }
                if (method.getName().equals("calculateTotal")
                        && method.getParameterCount() == 2) {
                    hasOverloadedMethod = true;
                }
            }
            check(overloadCount >= 2 && hasOverloadedMethod,
                    "FR-017: перевантажений метод calculateTotal відсутній");
        } catch (ExceptionInInitializerError notExpected) {
            throw new AssertionError("Перевірка перевантаження методів не виконана");
        }

        WorkOrder approvalOrder = receptionist.createWorkOrder(valid);
        Receptionist approvalReceptionist = receptionist;
        approvalReceptionist.acceptCar(approvalOrder);
        approvalReceptionist.prepareEstimate(approvalOrder);
        RepairTask approvalTask = new RepairTask("Погоджувальна перевірка", new BigDecimal("125.125"), true);
        check(approvalOrder.proposeAdditionalTask(approvalTask),
                "Не запропоновано тестову додаткову роботу");
        BigDecimal beforeApproval = approvalOrder.getEstimate().getTotal();
        check(owner.approveTask(approvalOrder, approvalTask),
                "Не погоджено тестову додаткову роботу");
        BigDecimal afterApproval = approvalOrder.getEstimate().getTotal();
        check(beforeApproval.compareTo(afterApproval) < 0,
                "Кошторис не перераховано одразу після погодження");
        BigDecimal expectedAfterApproval =
                Estimate.normalizeMoney(beforeApproval.add(approvalTask.getPrice()));
        check(afterApproval.compareTo(expectedAfterApproval) == 0,
                "Кошторис після погодження має некоректну суму");

        WorkOrder deadlineOrder = receptionist.createWorkOrder(valid);
        RepairTask deadlineTask = new RepairTask("Додаткова перевірка", new BigDecimal("100"), true);
        deadlineOrder.proposeAdditionalTask(deadlineTask);
        deadlineTask.expireDeadline();
        check(deadlineOrder.tryTransition(WorkOrderStatus.DEADLINE_EXPIRED, "тест дедлайну"),
                "Дедлайн не дозволено");
        check(!deadlineOrder.tryTransition(WorkOrderStatus.APPROVAL_PENDING,
                "повторне погодження"),
                "Повторне погодження після дедлайну дозволено");

        System.out.println("Успішно пройдено перевірок: " + assertions);
    }

    private static boolean isAllowed(WorkOrderStatus from, WorkOrderStatus to) {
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

    private static String snapshot(WorkOrder order) {
        StringBuilder result = new StringBuilder();
        result.append(order.getStatus()).append('|').append(order.getEstimate().getTotal()).append('|');
        for (RepairTask task : order.getTasks()) {
            result.append(task.getDescription()).append(':')
                    .append(task.getApprovalStatus()).append(':')
                    .append(task.isCompleted()).append(';');
        }
        for (SparePart part : order.getSpareParts()) {
            result.append(part.getName()).append(':')
                    .append(part.getQuantity()).append(':')
                    .append(part.getPrice()).append(';');
        }
        return result.toString();
    }
}
