package com.ecommerce.payment.controllers;

import com.ecommerce.payment.entities.ReconciliationReport;
import com.ecommerce.payment.repositories.ReconciliationReportRepository;
import com.ecommerce.payment.services.ReconciliationService;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** For administrators: read the latest reports or run a reconciliation right now. */
@RestController
@RequestMapping("/reconciliation")
@PreAuthorize("hasRole('ADMIN')")
public class ReconciliationController {

    private final ReconciliationService reconciliationService;
    private final ReconciliationReportRepository reportRepository;

    public ReconciliationController(ReconciliationService reconciliationService,
                                    ReconciliationReportRepository reportRepository) {
        this.reconciliationService = reconciliationService;
        this.reportRepository = reportRepository;
    }

    @GetMapping("/reports")
    public List<ReportDto> latest() {
        return reportRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, 30)).stream()
                .map(ReportDto::from).toList();
    }

    @PostMapping("/run")
    public ReportDto run() {
        return ReportDto.from(reconciliationService.reconcile());
    }

    public record ReportDto(String id, java.time.LocalDateTime runAt, int checked, int fixed, int mismatches,
                            int errors, String details) {
        static ReportDto from(ReconciliationReport r) {
            return new ReportDto(r.getId().toString(), r.getCreatedAt(), r.getChecked(), r.getFixed(),
                    r.getMismatches(), r.getErrors(), r.getDetails());
        }
    }
}
