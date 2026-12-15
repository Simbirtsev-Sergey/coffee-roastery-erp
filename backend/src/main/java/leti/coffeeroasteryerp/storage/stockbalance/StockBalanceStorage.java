package leti.coffeeroasteryerp.storage.stockbalance;

import leti.coffeeroasteryerp.dto.warehouse.StockBalanceDto;
import leti.coffeeroasteryerp.enums.StockLocation;

public interface StockBalanceStorage {
    StockBalanceDto.Page findBalances(final StockLocation location, final int page);
}
