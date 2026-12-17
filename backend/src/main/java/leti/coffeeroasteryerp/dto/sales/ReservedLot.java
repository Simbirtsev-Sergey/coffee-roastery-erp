package leti.coffeeroasteryerp.dto.sales;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ReservedLot(long id, long itemId, String number, LocalDate expiresOn, BigDecimal quantity) {}
