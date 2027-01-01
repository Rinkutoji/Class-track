package com.classtrack.repository;

import java.time.LocalDate;
import java.util.Collection;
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

    Optional<ClassEnrollment> findByStudentIdAndAcademicYearIdAndStatus(
            Long studentId, Long academicYearId, EnrollmentStatus status);

    /** Current classes of these students, leaving out closed years. */
    @Query("""
            select e from ClassEnrollment e
              join fetch e.schoolClass
              join fetch e.academicYear y
            where e.student.id in :studentIds
              and e.status = com.classtrack.entity.enums.EnrollmentStatus.ACTIVE
              and y.status <> com.classtrack.entity.enums.AcademicYearStatus.CLOSED
            order by y.startDate
            """)
    List<ClassEnrollment> findCurrent(@Param("studentIds") Collection<Long> studentIds);

    @Query("""
            select e from ClassEnrollment e
              join fetch e.student s
              join fetch s.user u
            where e.schoolClass.id = :classId
            order by e.status, u.fullName, e.id
            """)
    List<ClassEnrollment> findHistory(@Param("classId") Long classId);

    @Query("select e.schoolClass.id from ClassEnrollment e where e.id = :id")
    Optional<Long> findClassId(@Param("id") Long id);

    interface ClassCount {
        Long getClassId();

        Long getTotal();
    }

    @Query("""
            select e.schoolClass.id as classId, count(e) as total from ClassEnrollment e
            where e.schoolClass.id in :classIds
              and e.status = com.classtrack.entity.enums.EnrollmentStatus.ACTIVE
            group by e.schoolClass.id
            """)
    List<ClassCount> countActive(@Param("classIds") Collection<Long> classIds);

    @Query("""
            select count(e) > 0 from ClassEnrollment e
            where e.academicYear.id = :yearId
              and (e.enrolledOn < :start or e.enrolledOn > :end or e.leftOn > :end)
            """)
    boolean existsOutside(@Param("yearId") Long yearId, @Param("start") LocalDate start,
                          @Param("end") LocalDate end);
}
