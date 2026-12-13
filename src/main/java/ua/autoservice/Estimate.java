package ua.autoservice;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public class Estimate {
    private final String estimateId;
    private BigDecimal total;

    public Estimate(String estimateId) {
        this.estimateId = estimateId;
        this.total = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal normalizeMoney(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calculateTotal(List<RepairTask> tasks, List<SparePart> parts) {
        BigDecimal sum = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        for (RepairTask task : tasks) {
            if (!task.isAdditional() || task.getApprovalStatus() == RepairTask.ApprovalStatus.APPROVED) {
                sum = sum.add(task.getPrice());
            }
        }
        for (SparePart part : parts) {
            sum = sum.add(part.getPartPrice());
        }
        total = normalizeMoney(sum);
        return total;
    }

    public BigDecimal calculateTotal() { return total; }
    public BigDecimal getTotal() { return total; }
    public String getEstimateId() { return estimateId; }
}
