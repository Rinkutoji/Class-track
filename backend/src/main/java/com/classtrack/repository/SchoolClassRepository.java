package com.classtrack.repository;

import com.classtrack.entity.SchoolClass;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SchoolClassRepository extends JpaRepository<SchoolClass, Long> {

    List<SchoolClass> findByAcademicYearId(Long academicYearId);

    boolean existsByAcademicYearIdAndName(Long academicYearId, String name);
}
