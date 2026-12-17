package leti.coffeeroasteryerp.dto.procurement;

import java.time.LocalDate;

public record PurchaseOrderState(String status, LocalDate plannedDeliveryDate) {}
