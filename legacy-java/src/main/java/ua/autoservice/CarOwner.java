package ua.autoservice;

public class CarOwner extends Person implements IOrderProcessor {
    private final String ownerId;
    private Car car;

    public CarOwner(String fullName, String ownerId) {
        super(fullName);
        if (ownerId == null || ownerId.trim().isEmpty()) {
            throw new IllegalArgumentException("Ідентифікатор власника не може бути порожнім");
        }
        this.ownerId = ownerId.trim();
    }

    public CarOwner(String fullName, String ownerId, Car car) {
        this(fullName, ownerId);
        this.car = car;
    }

    public String getOwnerId() { return ownerId; }
    public Car getCar() { return car; }
    public void setCar(Car car) { this.car = car; }

    @Override
    public String getRole() { return "Власник"; }

    public boolean approveTask(WorkOrder order, RepairTask task) {
        if (order == null || task == null
                || order.getStatus() != WorkOrderStatus.APPROVAL_PENDING
                || !order.getTasks().contains(task)
                || !task.isAdditional()
                || !task.approve()) return false;
        return order.tryTransition(WorkOrderStatus.APPROVED, "Погодження власником");
    }

    public boolean rejectTask(WorkOrder order, RepairTask task) {
        if (order == null || task == null
                || order.getStatus() != WorkOrderStatus.APPROVAL_PENDING
                || !order.getTasks().contains(task)
                || !task.isAdditional()
                || !task.reject()) return false;
        return order.tryTransition(WorkOrderStatus.REJECTED, "Відхилення власником");
    }

    @Override
    public void processOrder(WorkOrder order) {
        System.out.println("Власник обробляє замовлення " + order.getOrderId()
                + "; поточний стан: " + order.getStatus() + ".");
    }
}
