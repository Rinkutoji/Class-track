package com.classtrack.repository;

import java.util.Optional;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import com.classtrack.entity.ClassSubject;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ClassSubjectRepository extends JpaRepository<ClassSubject, Long> {

    List<ClassSubject> findBySchoolClassId(Long classId);

    boolean existsBySchoolClassIdAndSubjectId(Long classId, Long subjectId);

    /** The class and year of a class subject, read before taking the year lock. */
    interface Location {
        Long getClassId();

        Long getYearId();
    }

    @Query("""
            select c.schoolClass.id as classId, c.schoolClass.academicYear.id as yearId
            from ClassSubject c where c.id = :id
            """)
    Optional<Location> locate(@Param("id") Long id);
}
