package com.classtrack.repository;

import com.classtrack.entity.GradingPeriod;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface GradingPeriodRepository extends JpaRepository<GradingPeriod, Long> {

    List<GradingPeriod> findByAcademicYearIdOrderByStartDate(Long academicYearId);

    List<GradingPeriod> findByParentId(Long parentId);

    boolean existsByAcademicYearId(Long academicYearId);
}
