package leti.coffeeroasteryerp.dto.report;

import leti.coffeeroasteryerp.enums.StockLocation;

public record StockReportRow(StockLocation location, long lotId, String lotNumber, long itemId, String itemName,
                             String unit, String quantity) {}
