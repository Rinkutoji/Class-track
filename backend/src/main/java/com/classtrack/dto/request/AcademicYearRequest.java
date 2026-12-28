package com.classtrack.dto.request;

import com.classtrack.validation.DateRange;
import com.classtrack.validation.ValidDateRange;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@ValidDateRange
public record AcademicYearRequest(
        @NotBlank @Size(max = 20) String name,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate) implements DateRange {
}
