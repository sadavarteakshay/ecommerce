package com.ecommerce.payment.repositories;

import com.ecommerce.payment.entities.ReconciliationReport;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReconciliationReportRepository extends JpaRepository<ReconciliationReport, UUID> {

    List<ReconciliationReport> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
