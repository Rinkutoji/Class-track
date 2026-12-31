package com.classtrack.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

public record EnrollRequest(@NotNull @Positive Long studentId, LocalDate enrolledOn) {
}
