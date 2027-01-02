package com.classtrack.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Type and period are fixed once created, so a score cannot move to another result. */
public record AssessmentUpdateRequest(
        @NotBlank @Size(max = 150) String title,
        @NotNull @DecimalMin("0.01") @Digits(integer = 4, fraction = 2) BigDecimal maxScore,
        @NotNull LocalDate assessmentDate) {
}
