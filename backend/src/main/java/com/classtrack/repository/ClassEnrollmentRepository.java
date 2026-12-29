package com.classtrack.repository;

import com.classtrack.entity.ClassEnrollment;
import com.classtrack.entity.enums.AcademicYearStatus;
import com.classtrack.entity.enums.EnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface ClassEnrollmentRepository extends JpaRepository<ClassEnrollment, Long> {

    List<ClassEnrollment> findBySchoolClassIdAndStatus(Long classId, EnrollmentStatus status);

    Optional<ClassEnrollment> findByStudentIdAndStatusAndAcademicYearStatus(
            Long studentId, EnrollmentStatus status, AcademicYearStatus yearStatus);

    @Query("""
            select count(e) > 0 from ClassEnrollment e, ClassTeacher ct
            where e.student.id = :studentId
              and e.status = com.classtrack.entity.enums.EnrollmentStatus.ACTIVE
              and ct.schoolClass = e.schoolClass
              and ct.teacher.id = :teacherId
            """)
    boolean existsInHomeroomClassOfTeacher(@Param("studentId") Long studentId,
                                           @Param("teacherId") Long teacherId);

    @Query("""
            select count(e) > 0 from ClassEnrollment e, TeacherSubjectAssignment a
            where e.student.id = :studentId
              and e.status = com.classtrack.entity.enums.EnrollmentStatus.ACTIVE
              and a.classSubject.schoolClass = e.schoolClass
              and a.teacher.id = :teacherId
              and a.endedOn is null
            """)
    boolean existsInSubjectClassOfTeacher(@Param("studentId") Long studentId,
                                          @Param("teacherId") Long teacherId);
}
