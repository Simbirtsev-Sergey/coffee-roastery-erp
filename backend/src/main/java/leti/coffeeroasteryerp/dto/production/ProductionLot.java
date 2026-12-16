package leti.coffeeroasteryerp.dto.production;

import leti.coffeeroasteryerp.dto.catalog.Catalog.ItemCategory;

public record ProductionLot(long id, long itemId, String itemName, ItemCategory category, String unit,
                            String number, String available) {}
