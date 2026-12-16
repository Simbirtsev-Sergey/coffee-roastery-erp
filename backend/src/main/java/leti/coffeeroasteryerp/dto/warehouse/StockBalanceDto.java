package leti.coffeeroasteryerp.dto.warehouse;

import leti.coffeeroasteryerp.dto.catalog.Catalog;

import java.time.LocalDate;
import java.util.List;

public record StockBalanceDto(long lotId, String lotNumber, long itemId, String itemName, Catalog.ItemCategory category,
                              String unit, LocalDate expiresOn, String origin, String quantity, String availableQuantity) {
    public record Page(List<StockBalanceDto> balances, long total, int pageSize) {}
}
