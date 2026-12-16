package leti.coffeeroasteryerp.storage.salesstock;

import leti.coffeeroasteryerp.dto.sales.ReservedLot;
import leti.coffeeroasteryerp.dto.sales.SalesLot;
import leti.coffeeroasteryerp.dto.sales.SalesOrderDto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface SalesStockStorage {
    List<SalesLot> lockEligibleLots(final long orderId, final LocalDate date);

    void reserve(final long orderId, final long lotId, final BigDecimal quantity);

    List<ReservedLot> lockReservedLots(final long orderId);

    List<SalesOrderDto.Reservation> findReservations(final long orderId);

    void release(final long orderId);

    void writeShipmentMovement(final long orderId, final ReservedLot lot);
}
