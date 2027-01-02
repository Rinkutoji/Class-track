package com.classtrack.dto.request;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/** The school decides which month opens Semester 2. Everything else follows from the year. */
public record PeriodSetupRequest(@NotNull LocalDate secondSemesterStart) {
}
