package leti.coffeeroasteryerp.dto.warehouse;

import java.math.BigDecimal;

public record StockBalance(BigDecimal physical, BigDecimal available) {}
