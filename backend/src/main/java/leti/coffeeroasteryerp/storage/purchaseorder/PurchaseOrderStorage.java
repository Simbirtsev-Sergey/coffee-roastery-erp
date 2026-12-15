package leti.coffeeroasteryerp.storage.purchaseorder;

import leti.coffeeroasteryerp.dto.procurement.PurchaseOrderDto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PurchaseOrderStorage {
    Optional<Long> insert(final long supplierId, final LocalDate plannedDeliveryDate, final long createdBy);

    boolean insertLine(final long orderId, final long itemId, final BigDecimal quantity);

    List<PurchaseOrderDto> findOrders(final int limit, final long offset);

    long countOrders();

    List<PurchaseOrderDto> findReceivableOrders(final int limit, final long offset);

    long countReceivableOrders();

    Optional<PurchaseOrderDto> findOrder(final long orderId);

    List<PurchaseOrderDto.Line> findLines(final long orderId);

    Optional<OrderState> findStateForUpdate(final long orderId);

    List<ApplicablePrice> findApplicablePrices(final long orderId);

    void fixPrices(final long orderId, final List<ApplicablePrice> prices);

    void markSent(final long orderId);

    void updateStatus(final long orderId, final String status);

    boolean updateHeader(final long orderId, final long supplierId, final LocalDate plannedDeliveryDate);

    void deleteLines(final long orderId);

    record OrderState(String status, LocalDate plannedDeliveryDate) {}

    record ApplicablePrice(long itemId, String itemName, BigDecimal unitPrice) {}
}
