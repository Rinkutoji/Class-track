package com.classtrack.dto.request;

import jakarta.validation.constraints.Positive;

/** A null teacher id removes the homeroom teacher. */
public record HomeroomRequest(@Positive Long teacherId) {
}
