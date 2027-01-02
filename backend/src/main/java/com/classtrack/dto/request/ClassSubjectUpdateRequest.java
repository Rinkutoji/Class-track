package com.classtrack.dto.request;

import com.classtrack.entity.enums.ActiveStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record ClassSubjectUpdateRequest(
        @NotNull @DecimalMin("0.01") @Digits(integer = 2, fraction = 2) BigDecimal coefficient,
        @NotNull ActiveStatus status) {
}
