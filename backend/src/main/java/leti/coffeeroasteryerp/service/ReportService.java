package leti.coffeeroasteryerp.service;

import leti.coffeeroasteryerp.dto.production.RoastingTask;
import leti.coffeeroasteryerp.dto.report.StockReportRow;
import leti.coffeeroasteryerp.dto.report.TradeReport;
import leti.coffeeroasteryerp.storage.production.ProductionStorage;
import leti.coffeeroasteryerp.storage.report.ReportStorage;
import org.apache.coyote.BadRequestException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class ReportService {
    private final ReportStorage reportStorage;
    private final ProductionStorage productionStorage;

    @Autowired
    public ReportService(final ReportStorage reportStorage, final ProductionStorage productionStorage) {
        this.reportStorage = reportStorage;
        this.productionStorage = productionStorage;
    }

    public TradeReport getSales(final LocalDate from, final LocalDate to) throws BadRequestException {
        validatePeriod(from, to);
        return withTotal(reportStorage.findSales(from, to));
    }

    public TradeReport getPurchases(final LocalDate from, final LocalDate to) throws BadRequestException {
        validatePeriod(from, to);
        return withTotal(reportStorage.findPurchases(from, to));
    }

    public List<StockReportRow> getStock() {
        return reportStorage.findStock();
    }

    public List<RoastingTask> getRoasting() {
        return productionStorage.findCompletedRoastingTasks();
    }

    private static void validatePeriod(final LocalDate from, final LocalDate to) throws BadRequestException {
        if (from.isAfter(to)) {
            throw new BadRequestException("Дата начала периода должна быть не позже даты окончания");
        }
    }

    private static TradeReport withTotal(final List<TradeReport.Line> lines) {
        BigDecimal total = BigDecimal.ZERO;
        for (var line : lines) {
            if (line.amount() == null) {
                return new TradeReport(lines, null);
            }
            total = total.add(line.amount());
        }
        return new TradeReport(lines, total.stripTrailingZeros().toPlainString());
    }
}
