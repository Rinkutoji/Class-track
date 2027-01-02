package com.classtrack.dto.response;

import com.classtrack.entity.enums.PeriodType;

import java.time.LocalDate;

public record GradingPeriodResponse(Long id, Long parentId, PeriodType periodType, String code, String name,
                                    LocalDate startDate, LocalDate endDate) {
}
