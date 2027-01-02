package com.classtrack.dto.response;

import com.classtrack.entity.enums.ScoreStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record ScoreHistoryResponse(Long id, String studentName, BigDecimal oldScore, BigDecimal newScore,
                                   ScoreStatus oldStatus, ScoreStatus newStatus, String reason,
                                   String changedBy, Instant changedAt) {
}
