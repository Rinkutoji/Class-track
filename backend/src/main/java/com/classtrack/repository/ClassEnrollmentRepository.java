package com.classtrack.repository;

import com.classtrack.entity.ClassEnrollment;
import com.classtrack.entity.enums.AcademicYearStatus;
import com.classtrack.entity.enums.EnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ClassEnrollmentRepository extends JpaRepository<ClassEnrollment, Long> {

    List<ClassEnrollment> findBySchoolClassIdAndStatus(Long classId, EnrollmentStatus status);

    Optional<ClassEnrollment> findByStudentIdAndStatusAndAcademicYearStatus(
            Long studentId, EnrollmentStatus status, AcademicYearStatus yearStatus);
}
