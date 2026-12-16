package ro.upt.ssd.restaurant.controller;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ro.upt.ssd.restaurant.dto.EarningsTipsReportDto;
import ro.upt.ssd.restaurant.service.EarningsTipsReportService;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/manager/reports")
public class EarningsTipsReportController {
    private final EarningsTipsReportService reportService;

    public EarningsTipsReportController(EarningsTipsReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/earnings-tips")
    public ResponseEntity<EarningsTipsReportDto> getEarningsTipsReport(
            @RequestParam("startDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam("endDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(reportService.getReport(startDate, endDate));
    }
}