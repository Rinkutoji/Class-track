package com.classtrack.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record ScoreSheetResponse(AssessmentResponse assessment, ClassSubjectResponse classSubject,
                                 boolean editable, List<Row> rows) {

    /**
     * @param active false for a student who has since left the class
     */
    public record Row(Long enrollmentId, String studentCode, String studentName, boolean active,
                      BigDecimal score, boolean exempt, Integer version) {
    }
}
