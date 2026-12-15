package leti.coffeeroasteryerp.storage.purchaseprice;

import leti.coffeeroasteryerp.dto.procurement.PurchasePriceDto;
import leti.coffeeroasteryerp.dto.procurement.PurchasePriceRequest;

import java.time.LocalDate;
import java.util.List;

public interface PurchasePriceStorage {
    List<PurchasePriceDto> findAll();

    boolean save(final PurchasePriceRequest request);

    boolean delete(final long supplierId, final long itemId, final LocalDate validFrom);
}
