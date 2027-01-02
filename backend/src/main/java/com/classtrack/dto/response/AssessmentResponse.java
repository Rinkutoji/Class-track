package com.classtrack.dto.response;

import com.classtrack.entity.enums.AssessmentType;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AssessmentResponse(Long id, Long classSubjectId, Long gradingPeriodId, String gradingPeriodName,
                                 AssessmentType assessmentType, String title, BigDecimal maxScore,
                                 LocalDate assessmentDate, long scoreCount) {
}
