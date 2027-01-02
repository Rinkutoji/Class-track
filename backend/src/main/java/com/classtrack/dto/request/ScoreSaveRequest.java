package com.classtrack.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record ScoreSaveRequest(
        @Size(max = 255) String reason,
        @NotEmpty @Size(max = 200) List<@NotNull @Valid Entry> entries) {

    /**
     * @param score   null means "not entered yet"; it is never treated as zero
     * @param version the version the screen was showing, or null if there was no score
     */
    public record Entry(
            @NotNull Long enrollmentId,
            @DecimalMin("0") @Digits(integer = 4, fraction = 2) BigDecimal score,
            boolean exempt,
            Integer version) {
    }
}
