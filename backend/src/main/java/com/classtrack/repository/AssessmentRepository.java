package com.classtrack.repository;

import java.util.Optional;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import com.classtrack.entity.Assessment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AssessmentRepository extends JpaRepository<Assessment, Long> {

    List<Assessment> findByClassSubjectIdAndGradingPeriodId(Long classSubjectId, Long gradingPeriodId);

    boolean existsByClassSubjectId(Long classSubjectId);

    /** Where an assessment belongs, read before taking the year lock. */
    interface Location {
        Long getClassSubjectId();

        Long getClassId();

        Long getYearId();
    }

    @Query("""
            select a.classSubject.id as classSubjectId, a.classSubject.schoolClass.id as classId,
                   a.classSubject.schoolClass.academicYear.id as yearId
            from Assessment a where a.id = :id
            """)
    Optional<Location> locate(@Param("id") Long id);

    List<Assessment> findByClassSubjectIdOrderByAssessmentDateAscIdAsc(Long classSubjectId);

    boolean existsByGradingPeriodAcademicYearId(Long academicYearId);
}
