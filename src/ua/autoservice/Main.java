package ua.autoservice;

import java.math.BigDecimal;

public class Main {
    public static void main(String[] args) {
        Receptionist receptionist = new Receptionist("Олена Приймальна", "REC-001");
        CarOwner owner = new CarOwner("Іван Власник", "OWN-001");
        Car car = new Car("TestMake", "TestModel", "DEMO-001");

        Appointment valid = new Appointment(owner, car, "Діагностика", "2026-12-14 10:00");
        receptionist.confirmAppointment(valid);
        receptionist.confirmAppointment(valid);

        Appointment incomplete = new Appointment(owner,
                new Car("TestMake", "TestModel", "DEMO-002"), "", "2026-12-14 11:00");
        receptionist.confirmAppointment(incomplete);

        WorkOrder order = receptionist.createWorkOrder(valid);
        receptionist.acceptCar(order);
        order.addTask(new Task("Діагностика та огляд", new BigDecimal("500")));
        receptionist.prepareEstimate(order);

        System.out.println("Початковий кошторис: " + order.getEstimate().getTotal() + " UAH");

        Task additional = new Task("Заміна гальмівної колодки", new BigDecimal("1200"), true);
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

        WorkOrder rejected = receptionist.createWorkOrder(valid);
        receptionist.acceptCar(rejected);
        rejected.addTask(new Task("Базова перевірка", new BigDecimal("300")));
        receptionist.prepareEstimate(rejected);
        Task extraRejected = new Task("Додаткова перевірка", new BigDecimal("100"), true);
        rejected.proposeAdditionalTask(extraRejected);
        owner.rejectTask(rejected, extraRejected);
        rejected.tryTransition(WorkOrderStatus.WORK_IN_PROGRESS, "Виконувати без додаткової роботи");

        rejected.suspend();
        rejected.resume();
        rejected.completeAllApproved();
        rejected.cancel();

        WorkOrder deadlineOrder = receptionist.createWorkOrder(valid);
        Task deadlineTask = new Task("Додаткова перевірка гальм", new BigDecimal("400"), true);
        deadlineOrder.proposeAdditionalTask(deadlineTask);
        deadlineTask.expireDeadline();
        deadlineOrder.tryTransition(WorkOrderStatus.DEADLINE_EXPIRED, "Дедлайн погодження");
        deadlineOrder.tryTransition(WorkOrderStatus.WORK_IN_PROGRESS, "Виконання без простроченої роботи");

        System.out.println("Демонстрація автосервісу завершена.");
    }
}
