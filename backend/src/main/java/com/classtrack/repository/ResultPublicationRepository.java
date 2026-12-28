package com.classtrack.repository;

import com.classtrack.entity.ResultPublication;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ResultPublicationRepository extends JpaRepository<ResultPublication, Long> {

    Optional<ResultPublication> findFirstBySchoolClassIdAndGradingPeriodIdOrderByRevisionDesc(
            Long classId, Long gradingPeriodId);
}
