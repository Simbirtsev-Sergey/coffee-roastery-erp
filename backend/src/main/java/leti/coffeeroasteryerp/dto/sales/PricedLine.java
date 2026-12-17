package leti.coffeeroasteryerp.dto.sales;

import java.math.BigDecimal;

public record PricedLine(long itemId, String name, BigDecimal quantity, BigDecimal unitPrice) {
    public SalesOrderDto.Line toDto() {
        return new SalesOrderDto.Line(itemId, name, decimal(quantity), decimal(unitPrice),
                unitPrice == null ? null : decimal(quantity.multiply(unitPrice)));
    }

    private static String decimal(final BigDecimal value) {
        return value == null ? null : value.stripTrailingZeros().toPlainString();
    }
}
