package leti.coffeeroasteryerp.dto.sales;

import java.time.LocalDate;

public record SalesLot(long id, long itemId, LocalDate expiresOn) {}
