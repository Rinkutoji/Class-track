package com.classtrack.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record ClassSubjectRequest(
        @NotNull Long classId,
        @NotNull Long subjectId,
        @NotNull @DecimalMin("0.01") @Digits(integer = 2, fraction = 2) BigDecimal coefficient) {
}
