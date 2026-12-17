package leti.coffeeroasteryerp.controller;

import leti.coffeeroasteryerp.dto.production.RoastingTask;
import leti.coffeeroasteryerp.dto.report.StockReportRow;
import leti.coffeeroasteryerp.dto.report.TradeReport;
import leti.coffeeroasteryerp.service.ReportService;
import org.apache.coyote.BadRequestException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
    private final ReportService reportService;

    @Autowired
    public ReportController(final ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/sales")
    public TradeReport getSales(
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) final LocalDate from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) final LocalDate to
    ) throws BadRequestException {
        return reportService.getSales(from, to);
    }

    @GetMapping("/purchases")
    public TradeReport getPurchases(
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) final LocalDate from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) final LocalDate to
    ) throws BadRequestException {
        return reportService.getPurchases(from, to);
    }

    @GetMapping("/stock")
    public List<StockReportRow> getStock() {
        return reportService.getStock();
    }

    @GetMapping("/roasting")
    public List<RoastingTask> getRoasting() {
        return reportService.getRoasting();
    }
}
