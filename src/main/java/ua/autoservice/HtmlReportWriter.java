package ua.autoservice;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class HtmlReportWriter {
    private final IWorkOrderRepository repository;

    public HtmlReportWriter(IWorkOrderRepository repository) {
        this.repository = repository;
    }

    public void write(Path path) {
        StringBuilder html = new StringBuilder();
        html.append("<!doctype html><html lang=\"uk\"><meta charset=\"UTF-8\"><title>Автосервіс</title>");
        html.append("<body><h1>Замовлення автосервісу</h1>");
        for (WorkOrder order : repository.findAll()) {
            html.append("<section><h2>").append(escape(order.getOrderId())).append("</h2>");
            html.append("<p>Стан: ").append(escape(order.getStatus().name())).append("</p>");
            html.append("<p>Кошторис: ").append(order.getEstimate().getTotal()).append(" UAH</p>");
            html.append("<ul>");
            for (RepairTask task : order.getTasks()) {
                html.append("<li>").append(escape(task.getDescription()))
                        .append("; ціна: ").append(task.getPrice())
                        .append("; додаткова: ").append(task.isAdditional())
                        .append("; погодження: ").append(task.getApprovalStatus())
                        .append("; виконано: ").append(task.isCompleted()).append("</li>");
            }
            html.append("</ul></section>");
        }
        html.append("</body></html>");
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, html, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Не вдалося створити target/autoservice.html", exception);
        }
    }

    private String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
