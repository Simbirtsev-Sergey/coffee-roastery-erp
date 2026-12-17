package leti.coffeeroasteryerp.service;

import leti.coffeeroasteryerp.dto.production.RoastingTask;
import leti.coffeeroasteryerp.dto.report.StockReportRow;
import leti.coffeeroasteryerp.dto.report.TradeReport;
import leti.coffeeroasteryerp.storage.production.ProductionStorage;
import leti.coffeeroasteryerp.storage.report.ReportStorage;
import lombok.extern.slf4j.Slf4j;
import org.apache.coyote.BadRequestException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Slf4j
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
        TradeReport report = withTotal(reportStorage.findSales(from, to));
        log.debug("Сформирован отчёт по продажам за {} — {}, строк: {}", from, to, report.lines().size());
        return report;
    }

    public TradeReport getPurchases(final LocalDate from, final LocalDate to) throws BadRequestException {
        validatePeriod(from, to);
        TradeReport report = withTotal(reportStorage.findPurchases(from, to));
        log.debug("Сформирован отчёт по закупкам за {} — {}, строк: {}", from, to, report.lines().size());
        return report;
    }

    public List<StockReportRow> getStock() {
        List<StockReportRow> rows = reportStorage.findStock();
        log.debug("Сформирован отчёт по физическим остаткам, строк: {}", rows.size());
        return rows;
    }

    public List<RoastingTask> getRoasting() {
        List<RoastingTask> tasks = productionStorage.findCompletedRoastingTasks();
        log.debug("Сформирован отчёт по завершённым заданиям на обжарку, строк: {}", tasks.size());
        return tasks;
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
