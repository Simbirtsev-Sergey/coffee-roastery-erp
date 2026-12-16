package leti.coffeeroasteryerp.dto.report;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record TradeReport(List<Line> lines, String totalAmount) {
    public record Line(Long operationId, Long orderId, LocalDate operationDate, String counterpartyName,
                       Long itemId, String itemName, String unit,
                       @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal quantity,
                       @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal unitPrice,
                       @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal amount) {}
}
