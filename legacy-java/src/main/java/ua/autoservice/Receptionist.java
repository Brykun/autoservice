package ua.autoservice;

import com.google.inject.Injector;
import java.util.HashSet;
import java.util.Set;
import java.util.HashMap;
import java.util.Map;

public class Receptionist extends Person implements IOrderProcessor {
    private final String employeeId;
    private final Set<String> confirmedSlots = new HashSet<>();
    private final Map<String, Appointment> confirmedAppointments = new HashMap<>();
    private final Injector injector;

    public Receptionist(String fullName, String employeeId) {
        this(fullName, employeeId, null);
    }

    public Receptionist(String fullName, String employeeId, Injector injector) {
        super(fullName);
        this.employeeId = employeeId;
        this.injector = injector;
    }

    public String getEmployeeId() { return employeeId; }
    public boolean isSlotAvailable(String desiredTime) {
        return desiredTime != null && !confirmedSlots.contains(desiredTime);
    }

    public boolean confirmAppointment(Appointment appointment) {
        if (appointment == null || !appointment.isComplete()) {
            System.out.println("Відмова запису: неповні дані.");
            return false;
        }
        if (!isSlotAvailable(appointment.getDesiredTime())) {
            System.out.println("Відмова запису: часовий слот " + appointment.getDesiredTime()
                    + " зайнятий.");
            return false;
        }
        confirmedSlots.add(appointment.getDesiredTime());
        WorkOrder order = createWorkOrderForDomain("WO-" + appointment.getCar().getRegistrationNumber());
        if (!order.tryTransition(WorkOrderStatus.APPOINTMENT_CONFIRMED, "Підтвердження запису")) {
            confirmedSlots.remove(appointment.getDesiredTime());
            return false;
        }
        confirmedAppointments.put(appointment.getDesiredTime(), appointment);
        System.out.println("Запис підтверджено для " + appointment.getOwner().getFullName()
                + ", автомобіль " + appointment.getCar().getMake() + " "
                + appointment.getCar().getModel() + ".");
        return true;
    }

    public boolean requestDiagnostic(CarOwner owner, Car car, String reason, String desiredTime) {
        if (owner == null || car == null || reason == null || reason.trim().isEmpty()
                || desiredTime == null || desiredTime.trim().isEmpty()) {
            System.out.println("Відмова запису: неповні дані.");
            return false;
        }
        return confirmAppointment(new Appointment(owner, car, reason, desiredTime));
    }

    public WorkOrder createWorkOrder(Appointment appointment) {
        if (appointment == null || !appointment.isComplete()) {
            System.out.println("Відмова створення замовлення: запис неповний.");
            return null;
        }
        Appointment confirmedAppointment =
                confirmedAppointments.get(appointment.getDesiredTime());
        if (confirmedAppointment != appointment) {
            System.out.println("Відмова створення замовлення: запис не підтверджено "
                    + "на відповідному часовому слоті.");
            return null;
        }
        WorkOrder order = createWorkOrderForDomain("WO-" + appointment.getCar().getRegistrationNumber());
        order.tryTransition(WorkOrderStatus.APPOINTMENT_CONFIRMED, "Підтвердження запису");
        order.tryTransition(WorkOrderStatus.DIAGNOSTICS, "Приймання автомобіля");
        order.addTask(new RepairTask("Діагностика та огляд", new java.math.BigDecimal("500")));
        order.tryTransition(WorkOrderStatus.ESTIMATE_PREPARED, "Створення кошторису");
        return order;
    }

    private WorkOrder createWorkOrderForDomain(String orderId) {
        if (injector == null) {
            throw new IllegalStateException("Receptionist потребує Injector для створення замовлення");
        }
        WorkOrder order = injector.getInstance(WorkOrder.class);
        order.setOrderId(orderId);
        order.restoreStatus(WorkOrderStatus.APPOINTMENT_REQUESTED);
        return order;
    }

    public boolean acceptCar(WorkOrder order) {
        if (order == null) return false;
        return order.tryTransition(WorkOrderStatus.DIAGNOSTICS, "Приймання автомобіля");
    }

    public boolean prepareEstimate(WorkOrder order) {
        if (order == null) return false;
        boolean ok = order.tryTransition(WorkOrderStatus.ESTIMATE_PREPARED, "Створення кошторису");
        if (ok) order.recalculateEstimate();
        return ok;
    }

    public void cancelAppointment(WorkOrder order, String desiredTime) {
        if (order.cancel() && desiredTime != null) {
            confirmedSlots.remove(desiredTime);
            confirmedAppointments.remove(desiredTime);
        }
    }

    @Override
    public String getRole() { return "Приймальник"; }

    @Override
    public void processOrder(WorkOrder order) {
        System.out.println("Приймальник обробляє замовлення " + order.getOrderId()
                + "; поточний стан: " + order.getStatus() + ".");
    }
}
