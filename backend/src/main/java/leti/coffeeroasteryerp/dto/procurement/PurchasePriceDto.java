package leti.coffeeroasteryerp.dto.procurement;

import java.time.LocalDate;

public record PurchasePriceDto(long supplierId, String supplierName, long itemId, String itemName,
                               LocalDate validFrom, String unitPrice) {}
