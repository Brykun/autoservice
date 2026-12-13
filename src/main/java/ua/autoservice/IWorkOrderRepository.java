package ua.autoservice;

import java.util.List;
import java.util.Optional;

public interface IWorkOrderRepository {
    void save(WorkOrder workOrder);
    Optional<WorkOrder> findById(String orderId);
    List<WorkOrder> findAll();
}
