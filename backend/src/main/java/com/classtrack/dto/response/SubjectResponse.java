package com.classtrack.dto.response;

import com.classtrack.entity.enums.ActiveStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record SubjectResponse(Long id, String code, String name, String description, BigDecimal defaultMaxScore,
                              ActiveStatus status, String createdByName, Instant createdAt, Instant updatedAt) {
}
