package com.classtrack.dto.response;

import com.classtrack.entity.enums.ActiveStatus;

import java.math.BigDecimal;
import java.util.List;

/**
 * @param canManage the signed-in user may assign teachers and change the coefficient
 * @param canGrade  the signed-in user may add assessments and enter scores
 */
public record ClassSubjectResponse(Long id, Long classId, String className, Long academicYearId,
                                   String academicYearName, boolean yearClosed, Long subjectId,
                                   String subjectCode, String subjectName, ActiveStatus subjectStatus,
                                   BigDecimal defaultMaxScore, BigDecimal coefficient, ActiveStatus status,
                                   List<TeacherOption> teachers, boolean canManage, boolean canGrade) {
}
