package com.gy.logsnap.repository;

import com.gy.logsnap.entity.DeclarationStatus;
import com.gy.logsnap.entity.TaxDeclaration;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaxDeclarationRepository extends JpaRepository<TaxDeclaration, Long> {

    List<TaxDeclaration> findByEmployeeIdAndFinancialYearOrderByTaxSectionAscIdAsc(Long employeeId, String financialYear);

    @EntityGraph(attributePaths = "employee")
    List<TaxDeclaration> findByStatusOrderByCreatedAtDesc(DeclarationStatus status);
}
