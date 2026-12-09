package leti.coffeeroasteryerp.dto.procurement;

import java.time.LocalDate;
import java.util.List;

public record PurchaseOrderDto(long id, long supplierId, String supplierName, LocalDate orderDate,
                               LocalDate plannedDeliveryDate, String status, String totalAmount) {
    public record Line(long itemId, String itemName, String unit, String quantity, String unitPrice, String amount,
                       String receivedQuantity, String remainingQuantity) {}

    public record Details(PurchaseOrderDto order, List<Line> lines) {}

    public record Page(List<PurchaseOrderDto> orders, long total, int pageSize) {}
}
