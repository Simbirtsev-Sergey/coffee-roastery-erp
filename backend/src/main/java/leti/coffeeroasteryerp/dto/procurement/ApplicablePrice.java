package leti.coffeeroasteryerp.dto.procurement;

import java.math.BigDecimal;

public record ApplicablePrice(long itemId, String itemName, BigDecimal unitPrice) {}
