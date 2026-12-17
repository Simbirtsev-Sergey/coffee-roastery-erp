package leti.coffeeroasteryerp.storage.warehouseoperation;

import leti.coffeeroasteryerp.dto.warehouse.StockBalance;
import leti.coffeeroasteryerp.dto.warehouse.WarehouseLot;
import leti.coffeeroasteryerp.enums.StockLocation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface WarehouseOperationStorage {
    boolean startOperation(final UUID operationId, final Kind kind, final String payload, final long postedBy);

    long insertPurchaseReceipt(final long orderId, final UUID operationId);

    Optional<Long> insertPurchasedLot(final long itemId, final String lotNumber, final LocalDate expiresOn);

    void insertReceiptLine(final long receiptId, final long orderId, final long itemId, final long lotId, final BigDecimal quantity);

    Optional<WarehouseLot> findLotForUpdate(final long lotId);

    StockBalance findBalance(final long lotId, final StockLocation location);

    boolean hasFinishedGoodsReceipt(final long lotId);

    void addMovement(final UUID operationId, final long lotId, final StockLocation location, final BigDecimal quantity);

    enum Kind { PURCHASE_RECEIPT, PRODUCTION_TRANSFER, FINISHED_GOODS_RECEIPT }
}
