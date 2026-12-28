package com.classtrack.dto.request;

import com.classtrack.entity.enums.ScoreListVisibility;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ClassRequest(
        @NotNull @Positive Long academicYearId,
        @NotBlank @Size(max = 50) String name,
        @Size(max = 20) String gradeLevel,
        ScoreListVisibility scoreListVisibility) {
}
