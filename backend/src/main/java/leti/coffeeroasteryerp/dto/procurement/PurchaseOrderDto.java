package leti.coffeeroasteryerp.dto.procurement;

import java.time.LocalDate;
import java.util.List;

public record PurchaseOrderDto(long id, long supplierId, String supplierName, LocalDate plannedDeliveryDate,
                               String status) {
    public record Line(long itemId, String quantity) {}

    public record Details(PurchaseOrderDto order, List<Line> lines) {}

    public record Page(List<PurchaseOrderDto> orders, long total, int pageSize) {}
}
