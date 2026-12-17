package leti.coffeeroasteryerp.dto.warehouse;

import leti.coffeeroasteryerp.dto.catalog.Catalog;

public record WarehouseLot(String number, String origin, Catalog.ItemCategory category, long itemId, String unit) {}
