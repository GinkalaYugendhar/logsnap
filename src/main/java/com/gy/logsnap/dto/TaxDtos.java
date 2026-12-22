package com.gy.logsnap.dto;

import com.gy.logsnap.entity.DeclarationStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class TaxDtos {

    private TaxDtos() {
    }

    public record DeclarationRequest(
            @NotBlank @Pattern(regexp = "^\\d{4}-\\d{2}$", message = "Use the format 2026-27") String financialYear,
            @NotBlank @Pattern(regexp = "^(80C|80D|80CCD|24B|HRA|LTA|FBP|OTHER)$",
                    message = "Unsupported section") String taxSection,
            @Size(max = 200) String description,
            @NotNull @Positive BigDecimal amount) {
    }

    public record ProofRequest(@NotBlank @Size(max = 200) String proofReference) {
    }

    public record VerifyRequest(boolean approved) {
    }

    public record DeclarationDto(Long id, Long employeeId, String employeeName, String financialYear,
                                 String taxSection, String description, BigDecimal amount,
                                 DeclarationStatus status, String proofReference, Instant createdAt) {
    }

    public record Statement(String financialYear, BigDecimal annualCtc, BigDecimal grossYtd, BigDecimal pfYtd,
                            BigDecimal professionalTaxYtd, BigDecimal tdsYtd, BigDecimal standardDeduction,
                            BigDecimal taxableIncome, BigDecimal estimatedAnnualTax, BigDecimal balanceTax,
                            BigDecimal totalDeclared, String regime, List<String> notes) {
    }
}
