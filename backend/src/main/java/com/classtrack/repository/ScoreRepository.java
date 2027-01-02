package com.classtrack.repository;

import java.math.BigDecimal;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import com.classtrack.entity.Score;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ScoreRepository extends JpaRepository<Score, Long> {

    List<Score> findByAssessmentId(Long assessmentId);

    List<Score> findByEnrollmentId(Long enrollmentId);

    Optional<Score> findByAssessmentIdAndEnrollmentId(Long assessmentId, Long enrollmentId);

    boolean existsByAssessmentId(Long assessmentId);

    long countByAssessmentId(Long assessmentId);

    @Query("select max(s.score) from Score s where s.assessment.id = :assessmentId")
    Optional<BigDecimal> highestScore(@Param("assessmentId") Long assessmentId);
}
