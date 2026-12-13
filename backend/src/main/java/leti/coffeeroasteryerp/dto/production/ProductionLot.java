package leti.coffeeroasteryerp.dto.production;

import leti.coffeeroasteryerp.model.Catalog.ItemCategory;

public record ProductionLot(long id, long itemId, String itemName, ItemCategory category, String unit,
                            String number, String available) {}
