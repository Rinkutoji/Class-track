package com.classtrack.dto.request;

import com.classtrack.entity.enums.ActiveStatus;
import com.classtrack.entity.enums.ScoreListVisibility;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** A class never moves to another academic year. */
public record ClassUpdateRequest(
        @NotBlank @Size(max = 50) String name,
        @Size(max = 20) String gradeLevel,
        @NotNull ScoreListVisibility scoreListVisibility,
        @NotNull ActiveStatus status) {
}
