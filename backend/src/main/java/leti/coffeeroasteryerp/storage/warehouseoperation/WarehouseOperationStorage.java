package leti.coffeeroasteryerp.storage.warehouseoperation;

import leti.coffeeroasteryerp.enums.StockLocation;
import leti.coffeeroasteryerp.model.Catalog;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface WarehouseOperationStorage {
    boolean startOperation(final UUID operationId, final Kind kind, final String payload, final long postedBy);

    long insertPurchaseReceipt(final long orderId, final UUID operationId);

    Optional<Long> insertPurchasedLot(final long itemId, final String lotNumber, final LocalDate expiresOn);

    void insertReceiptLine(final long receiptId, final long orderId, final long itemId, final long lotId, final BigDecimal quantity);

    Optional<Lot> findLotForUpdate(final long lotId);

    Balance findBalance(final long lotId, final StockLocation location);

    boolean hasFinishedGoodsReceipt(final long lotId);

    void addMovement(final UUID operationId, final long lotId, final StockLocation location, final BigDecimal quantity);

    enum Kind { PURCHASE_RECEIPT, PRODUCTION_TRANSFER, FINISHED_GOODS_RECEIPT }

    record Lot(String number, String origin, Catalog.ItemCategory category, long itemId, String unit) {}

    record Balance(BigDecimal physical, BigDecimal available) {}
}
