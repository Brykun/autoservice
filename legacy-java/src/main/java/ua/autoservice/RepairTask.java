package ua.autoservice;

import java.math.BigDecimal;
import java.util.UUID;

public class RepairTask {
    public enum ApprovalStatus { PENDING, APPROVED, REJECTED, DEADLINE_EXPIRED }

    private final String taskId;
    private String description;
    private BigDecimal price;
    private final boolean additional;
    private ApprovalStatus approvalStatus;
    private boolean completed;

    public RepairTask(String description, BigDecimal price) {
        this(description, price, false);
    }

    public RepairTask(String description, BigDecimal price, boolean additional) {
        this("RT-" + UUID.randomUUID(), description, price, additional);
    }

    public RepairTask(String taskId, String description, BigDecimal price, boolean additional) {
        if (taskId == null || taskId.trim().isEmpty()) {
            throw new IllegalArgumentException("Ідентифікатор роботи не може бути порожнім");
        }
        if (description == null || description.trim().isEmpty()) {
            throw new IllegalArgumentException("Опис роботи не може бути порожнім");
        }
        if (price == null || price.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Ціна роботи не може бути від’ємною");
        }
        this.taskId = taskId.trim();
        this.description = description.trim();
        this.price = Estimate.normalizeMoney(price);
        this.additional = additional;
        this.approvalStatus = PENDING_APPROVAL();
    }

    private static ApprovalStatus PENDING_APPROVAL() {
        return ApprovalStatus.PENDING;
    }

    public String getDescription() { return description; }
    public String getTaskId() { return taskId; }
    public BigDecimal getPrice() { return price; }
    public boolean isAdditional() { return additional; }
    public ApprovalStatus getApprovalStatus() { return approvalStatus; }

    public boolean approve() {
        if (approvalStatus == ApprovalStatus.PENDING) {
            approvalStatus = ApprovalStatus.APPROVED;
            return true;
        }
        return false;
    }

    public boolean reject() {
        if (approvalStatus == ApprovalStatus.PENDING) {
            approvalStatus = ApprovalStatus.REJECTED;
            return true;
        }
        return false;
    }

    public boolean expireDeadline() {
        if (approvalStatus == ApprovalStatus.PENDING) {
            approvalStatus = ApprovalStatus.DEADLINE_EXPIRED;
            return true;
        }
        return false;
    }

    public void setCompleted(boolean completed) { this.completed = completed; }
    public boolean isCompleted() { return completed; }

    public void setApprovalStatus(ApprovalStatus approvalStatus) {
        if (approvalStatus == null) throw new IllegalArgumentException("Статус погодження не може бути порожнім");
        this.approvalStatus = approvalStatus;
    }
}
