package com.classtrack.repository;

import com.classtrack.entity.Assessment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AssessmentRepository extends JpaRepository<Assessment, Long> {

    List<Assessment> findByClassSubjectIdAndGradingPeriodId(Long classSubjectId, Long gradingPeriodId);

    boolean existsByClassSubjectId(Long classSubjectId);
}
