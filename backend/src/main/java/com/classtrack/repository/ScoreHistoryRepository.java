package com.classtrack.repository;

import com.classtrack.entity.ScoreHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ScoreHistoryRepository extends JpaRepository<ScoreHistory, Long> {

    List<ScoreHistory> findByScoreIdOrderByChangedAtDesc(Long scoreId);

    List<ScoreHistory> findByScoreAssessmentIdOrderByChangedAtDescIdDesc(Long assessmentId);
}
