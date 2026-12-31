package com.classtrack.repository;

import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;
import com.classtrack.entity.SchoolClass;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SchoolClassRepository extends JpaRepository<SchoolClass, Long> {

    List<SchoolClass> findByAcademicYearId(Long academicYearId);

    boolean existsByAcademicYearIdAndName(Long academicYearId, String name);

    List<SchoolClass> findByAcademicYearIdOrderByName(Long academicYearId);

    /** Reads only the id, so the class is loaded fresh after its year is locked. */
    @Query("select c.academicYear.id from SchoolClass c where c.id = :id")
    Optional<Long> findYearId(@Param("id") Long id);
}
