package leti.coffeeroasteryerp.storage.salesprice;

import leti.coffeeroasteryerp.dto.sales.SalesPrice;

import java.time.LocalDate;
import java.util.List;

public interface SalesPriceStorage {
    List<SalesPrice> findAll();

    boolean save(final SalesPrice.Request request);

    boolean delete(final Long buyerId, final long itemId, final LocalDate validFrom);
}
