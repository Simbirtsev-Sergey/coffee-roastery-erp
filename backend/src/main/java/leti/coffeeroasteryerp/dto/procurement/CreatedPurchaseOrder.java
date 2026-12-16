package leti.coffeeroasteryerp.dto.procurement;

import java.time.LocalDate;

public record CreatedPurchaseOrder(long id, String status, LocalDate plannedDeliveryDate) {}
