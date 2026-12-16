package leti.coffeeroasteryerp.storage.salesorder;

import leti.coffeeroasteryerp.dto.sales.PricedLine;
import leti.coffeeroasteryerp.dto.sales.SalesOrderDto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface SalesOrderStorage {
    Optional<Long> insertOrder(final long buyerId, final long createdBy);

    boolean updateBuyer(final long orderId, final long buyerId);

    boolean insertLine(final long orderId, final long itemId, final BigDecimal quantity);

    void deleteLines(final long orderId);

    Optional<String> findStatusForUpdate(final long orderId);

    void updateStatus(final long orderId, final String status);

    void markShipped(final long orderId);

    List<SalesOrderDto> findOrders(final int limit, final long offset);

    long countOrders();

    Optional<SalesOrderDto> findOrder(final long id);

    List<PricedLine> findLines(final long id);

    void fixPrices(final long orderId, final List<PricedLine> lines);
}
