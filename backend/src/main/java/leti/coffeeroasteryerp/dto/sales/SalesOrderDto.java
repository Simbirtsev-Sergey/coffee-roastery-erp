package leti.coffeeroasteryerp.dto.sales;

import java.time.LocalDate;
import java.util.List;

public record SalesOrderDto(long id, long buyerId, String buyerName, LocalDate orderDate, String status, String totalAmount) {
    public record Line(long itemId, String itemName, String quantity, String unitPrice, String amount) {}

    public record Reservation(long lotId, String lotNumber, String itemName, LocalDate expiresOn, String quantity,
                              boolean active) {}

    public record Details(SalesOrderDto order, List<Line> lines, List<Reservation> reservations) {}

    public record Page(List<SalesOrderDto> orders, long total, int pageSize) {}
}
