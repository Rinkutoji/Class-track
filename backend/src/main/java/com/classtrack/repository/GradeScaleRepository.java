package com.classtrack.repository;

import com.classtrack.entity.GradeScale;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface GradeScaleRepository extends JpaRepository<GradeScale, Long> {

    Optional<GradeScale> findByAcademicYearId(Long academicYearId);
}
