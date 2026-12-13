package ua.autoservice;

import java.math.BigDecimal;

public class SparePart {
    private final String name;
    private final BigDecimal price;
    private final int quantity;

    public SparePart(String name, BigDecimal price, int quantity) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Назва запчастини не може бути порожньою");
        }
        if (price == null || price.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Ціна запчастини не може бути від’ємною");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Кількість запчастини має бути цілим додатним числом");
        }
        this.name = name.trim();
        this.price = Estimate.normalizeMoney(price);
        this.quantity = quantity;
    }

    public String getName() { return name; }
    public BigDecimal getPrice() { return price; }
    public int getQuantity() { return quantity; }
    public BigDecimal getPartPrice() {
        return Estimate.normalizeMoney(price.multiply(BigDecimal.valueOf(quantity)));
    }
}
