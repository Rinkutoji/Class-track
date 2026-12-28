package com.classtrack.repository;

import com.classtrack.entity.AcademicYear;
import com.classtrack.entity.enums.AcademicYearStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface AcademicYearRepository extends JpaRepository<AcademicYear, Long> {

    Optional<AcademicYear> findByStatus(AcademicYearStatus status);

    boolean existsByName(String name);
}
