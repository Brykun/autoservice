package ua.autoservice;

import com.google.inject.Guice;
import com.google.inject.Injector;
import java.nio.file.Path;
import java.math.BigDecimal;

public class Main {
    public static void main(String[] args) {
        Injector injector = Guice.createInjector(new AutoServiceModule());
        IWorkOrderRepository repository = injector.getInstance(IWorkOrderRepository.class);
        Receptionist receptionist = new Receptionist("Олена Приймальна", "REC-001", injector);
        CarOwner owner = new CarOwner("Іван Власник", "OWN-001");
        Car car = new Car("TestMake", "TestModel", "DEMO-001");

        Appointment valid = new Appointment(owner, car, "Діагностика", "2026-12-14 10:00");
        receptionist.confirmAppointment(valid);
        receptionist.confirmAppointment(valid);

        Appointment incomplete = new Appointment(owner,
                new Car("TestMake", "TestModel", "DEMO-002"), "", "2026-12-14 11:00");
        receptionist.confirmAppointment(incomplete);

        WorkOrder order = receptionist.createWorkOrder(valid);
        order.setOrderId("WO-DEMO-001");
        receptionist.acceptCar(order);
        order.addTask(new RepairTask("Діагностика та огляд", new BigDecimal("500")));
        receptionist.prepareEstimate(order);

        System.out.println("Початковий кошторис: " + order.getEstimate().getTotal() + " UAH");

        RepairTask additional = new RepairTask("Заміна гальмівної колодки", new BigDecimal("1200"), true);
        order.proposeAdditionalTask(additional);
        owner.approveTask(order, additional);
        additional.setCompleted(true);
        order.tryTransition(WorkOrderStatus.WORK_IN_PROGRESS, "Розпочати виконання");

        Mechanic mechanic = new Mechanic("Максим Механік", "MECH-001",
                new PartsSupplyService());
        mechanic.registerSparePart(order,
                new SparePart("Гальмівна колодка", new BigDecimal("750"), 2));
        System.out.println("Поточний кошторис: " + order.getEstimate().getTotal() + " UAH");

        mechanic.completeApprovedWork(order);
        order.save();
        System.out.println("Підтверджене збереження замовлення: " + order.getOrderId());

        WorkOrder rejected = receptionist.createWorkOrder(valid);
        rejected.setOrderId("WO-DEMO-002");
        receptionist.acceptCar(rejected);
        rejected.addTask(new RepairTask("Базова перевірка", new BigDecimal("300")));
        receptionist.prepareEstimate(rejected);
        RepairTask extraRejected = new RepairTask("Додаткова перевірка", new BigDecimal("100"), true);
        rejected.proposeAdditionalTask(extraRejected);
        owner.rejectTask(rejected, extraRejected);
        rejected.tryTransition(WorkOrderStatus.WORK_IN_PROGRESS, "Виконувати без додаткової роботи");

        rejected.suspend();
        rejected.resume();
        rejected.completeAllApproved();
        rejected.cancel();
        rejected.save();
        System.out.println("Підтверджене збереження замовлення: " + rejected.getOrderId());

        WorkOrder deadlineOrder = receptionist.createWorkOrder(valid);
        deadlineOrder.setOrderId("WO-DEMO-003");
        RepairTask deadlineTask = new RepairTask("Додаткова перевірка гальм", new BigDecimal("400"), true);
        deadlineOrder.proposeAdditionalTask(deadlineTask);
        deadlineTask.expireDeadline();
        deadlineOrder.tryTransition(WorkOrderStatus.DEADLINE_EXPIRED, "Дедлайн погодження");
        deadlineOrder.tryTransition(WorkOrderStatus.WORK_IN_PROGRESS, "Виконання без простроченої роботи");
        deadlineOrder.save();
        System.out.println("Підтверджене збереження замовлення: " + deadlineOrder.getOrderId());

        for (WorkOrder stored : repository.findAll()) {
            System.out.println("Прочитано з БД: " + stored.getOrderId()
                    + ", стан " + stored.getStatus()
                    + ", кошторис " + stored.getEstimate().getTotal() + " UAH");
        }
        new HtmlReportWriter(repository).write(Path.of("target/autoservice.html"));
        System.out.println("Створено target/autoservice.html");

        System.out.println("Демонстрація автосервісу завершена.");
    }
}
