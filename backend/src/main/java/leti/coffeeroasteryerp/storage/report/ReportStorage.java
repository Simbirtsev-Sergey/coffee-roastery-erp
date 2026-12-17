package leti.coffeeroasteryerp.storage.report;

import leti.coffeeroasteryerp.dto.report.StockReportRow;
import leti.coffeeroasteryerp.dto.report.TradeReport;

import java.time.LocalDate;
import java.util.List;

public interface ReportStorage {
    List<TradeReport.Line> findSales(LocalDate from, LocalDate to);

    List<TradeReport.Line> findPurchases(LocalDate from, LocalDate to);

    List<StockReportRow> findStock();
}
