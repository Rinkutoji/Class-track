package com.classtrack.dto.request;

import com.classtrack.entity.enums.AcademicYearStatus;
import jakarta.validation.constraints.NotNull;

public record AcademicYearStatusRequest(@NotNull AcademicYearStatus status) {
}
