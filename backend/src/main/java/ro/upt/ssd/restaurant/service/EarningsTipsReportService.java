package ro.upt.ssd.restaurant.service;

import ro.upt.ssd.restaurant.dto.EarningsTipsReportDto;

import java.time.LocalDate;

public interface EarningsTipsReportService {
    EarningsTipsReportDto getReport(LocalDate startDate, LocalDate endDate);
}