package ua.autoservice;

public class Mechanic extends Person implements IOrderProcessor {
    private final String employeeId;
    private PartsSupplyService partsSupplyService;

    public Mechanic(String fullName, String employeeId) {
        super(fullName);
        this.employeeId = employeeId;
    }

    public Mechanic(String fullName, String employeeId, PartsSupplyService partsSupplyService) {
        this(fullName, employeeId);
        this.partsSupplyService = partsSupplyService;
    }

    public void setPartsSupplyService(PartsSupplyService partsSupplyService) {
        this.partsSupplyService = partsSupplyService;
    }

    public boolean registerSparePart(WorkOrder order, SparePart part) {
        if (order == null || part == null) {
            System.out.println("Відмова постачання: замовлення або запчастина не вказані.");
            return false;
        }
        if (!order.canAddSparePart()) {
            System.out.println("Відмова постачання: недопустимий поточний стан "
                    + order.getStatus() + ".");
            return false;
        }
        if (partsSupplyService == null || !partsSupplyService.supply(part)) return false;
        return order.addSparePart(part);
    }

    public void completeApprovedWork(WorkOrder order) {
        if (order != null) order.completeAllApproved();
    }

    public String getEmployeeId() { return employeeId; }

    @Override
    public String getRole() { return "Механік"; }

    @Override
    public void processOrder(WorkOrder order) {
        System.out.println("Механік обробляє замовлення " + order.getOrderId()
                + "; поточний стан: " + order.getStatus() + ".");
    }
}
