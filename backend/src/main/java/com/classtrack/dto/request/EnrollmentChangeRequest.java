package com.classtrack.dto.request;

import com.classtrack.entity.enums.EnrollmentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

/** Ends an enrollment: TRANSFERRED needs a target class, WITHDRAWN does not. */
public record EnrollmentChangeRequest(
        @NotNull EnrollmentStatus status,
        @Positive Long targetClassId,
        LocalDate date) {
}
