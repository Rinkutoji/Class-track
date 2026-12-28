package com.classtrack.repository;

import com.classtrack.entity.GradeScaleBand;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface GradeScaleBandRepository extends JpaRepository<GradeScaleBand, Long> {

    List<GradeScaleBand> findByScaleIdOrderByMinPercentDesc(Long scaleId);
}
