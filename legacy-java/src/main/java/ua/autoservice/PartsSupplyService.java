package ua.autoservice;

public class PartsSupplyService {
    private boolean available = true;

    public PartsSupplyService() {}

    public PartsSupplyService(boolean available) {
        this.available = available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public boolean supply(SparePart part) {
        if (part == null || !available) {
            System.out.println("Постачання: відмова — запчастина не передана.");
            return false;
        }
        System.out.println("Постачання: запчастину \"" + part.getName()
                + "\" у кількості " + part.getQuantity() + " успішно отримано.");
        return true;
    }
}
