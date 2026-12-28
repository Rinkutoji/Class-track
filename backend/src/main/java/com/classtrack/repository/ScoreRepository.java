package com.classtrack.repository;

import com.classtrack.entity.Score;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ScoreRepository extends JpaRepository<Score, Long> {

    List<Score> findByAssessmentId(Long assessmentId);

    List<Score> findByEnrollmentId(Long enrollmentId);

    Optional<Score> findByAssessmentIdAndEnrollmentId(Long assessmentId, Long enrollmentId);

    boolean existsByAssessmentId(Long assessmentId);
}
