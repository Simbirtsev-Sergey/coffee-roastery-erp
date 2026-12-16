package leti.coffeeroasteryerp.dto.catalog;

import leti.coffeeroasteryerp.dto.catalog.Catalog.ItemCategory;

public record Item(long id, String name, ItemCategory category, String unit) {}
