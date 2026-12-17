package leti.coffeeroasteryerp.storage.report;

import leti.coffeeroasteryerp.dto.report.StockReportRow;
import leti.coffeeroasteryerp.dto.report.TradeReport;
import leti.coffeeroasteryerp.enums.StockLocation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public class ReportDbStorage implements ReportStorage {
    private static final RowMapper<TradeReport.Line> TRADE_LINE_MAPPER = (row, index) -> new TradeReport.Line(
            row.getLong("operation_id"), row.getLong("order_id"), row.getObject("operation_date", LocalDate.class),
            row.getString("counterparty_name"), row.getLong("item_id"), row.getString("item_name"), row.getString("unit"),
            row.getBigDecimal("quantity"), row.getBigDecimal("unit_price"), row.getBigDecimal("amount"));

    private final JdbcTemplate jdbc;

    @Autowired
    public ReportDbStorage(final JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<TradeReport.Line> findSales(final LocalDate from, final LocalDate to) {
        return jdbc.query("""
                SELECT o.id AS operation_id, o.id AS order_id,
                       (o.shipped_at AT TIME ZONE 'Europe/Moscow')::date AS operation_date,
                       c.name AS counterparty_name, i.id AS item_id, i.name AS item_name, i.unit,
                       l.quantity, trim_scale(l.fixed_unit_price) AS unit_price,
                       trim_scale(l.quantity * l.fixed_unit_price) AS amount
                FROM sales_orders o
                JOIN sales_order_lines l ON l.order_id = o.id
                JOIN counterparties c ON c.id = o.buyer_id
                JOIN catalog_items i ON i.id = l.item_id
                WHERE o.status = 'SHIPPED' AND (o.shipped_at AT TIME ZONE 'Europe/Moscow')::date BETWEEN ? AND ?
                ORDER BY operation_date DESC, o.id DESC, i.name, i.id
                """, TRADE_LINE_MAPPER, from, to);
    }

    @Override
    public List<TradeReport.Line> findPurchases(final LocalDate from, final LocalDate to) {
        return jdbc.query("""
                SELECT r.id AS operation_id, r.order_id,
                       (w.posted_at AT TIME ZONE 'Europe/Moscow')::date AS operation_date,
                       c.name AS counterparty_name, i.id AS item_id, i.name AS item_name, i.unit,
                       trim_scale(sum(l.quantity)) AS quantity, trim_scale(p.fixed_unit_price) AS unit_price,
                       trim_scale(round(sum(l.quantity) * p.fixed_unit_price, 3)) AS amount
                FROM purchase_receipts r
                JOIN warehouse_operations w ON w.id = r.operation_id AND w.kind = 'PURCHASE_RECEIPT'
                JOIN purchase_orders o ON o.id = r.order_id
                JOIN counterparties c ON c.id = o.supplier_id
                JOIN purchase_receipt_lines l ON l.receipt_id = r.id
                JOIN purchase_order_lines p ON p.order_id = r.order_id AND p.item_id = l.item_id
                JOIN catalog_items i ON i.id = l.item_id
                WHERE r.status = 'POSTED' AND (w.posted_at AT TIME ZONE 'Europe/Moscow')::date BETWEEN ? AND ?
                GROUP BY r.id, w.posted_at, c.name, i.id, i.name, i.unit, p.fixed_unit_price
                ORDER BY operation_date DESC, r.id DESC, i.name, i.id
                """, TRADE_LINE_MAPPER, from, to);
    }

    @Override
    public List<StockReportRow> findStock() {
        return jdbc.query("""
                SELECT b.location, l.id AS lot_id, l.lot_number, i.id AS item_id, i.name, i.unit, b.quantity
                FROM stock_balances b
                JOIN stock_lots l ON l.id = b.lot_id
                JOIN catalog_items i ON i.id = l.item_id
                ORDER BY CASE b.location WHEN 'RAW_MATERIAL_WAREHOUSE' THEN 1 WHEN 'PRODUCTION' THEN 2 ELSE 3 END,
                         i.name, l.lot_number, l.id
                """, (row, index) -> new StockReportRow(StockLocation.valueOf(row.getString("location")),
                row.getLong("lot_id"), row.getString("lot_number"), row.getLong("item_id"), row.getString("name"),
                row.getString("unit"), row.getBigDecimal("quantity").stripTrailingZeros().toPlainString()));
    }
}
