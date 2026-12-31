package com.classtrack.repository;

import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import com.classtrack.entity.enums.ActiveStatus;
import com.classtrack.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByUserId(Long userId);

    boolean existsByStudentCode(String studentCode);

    @EntityGraph(attributePaths = "user")
    @Query("""
            select s from Student s
            where (lower(s.studentCode) like lower(concat('%', :term, '%'))
                   or lower(s.user.fullName) like lower(concat('%', :term, '%')))
              and (:status is null or s.user.status = :status)
              and (:yearId is null or not exists (
                    select e.id from ClassEnrollment e
                    where e.student = s and e.academicYear.id = :yearId
                      and e.status = com.classtrack.entity.enums.EnrollmentStatus.ACTIVE))
            order by s.user.fullName, s.id
            """)
    Page<Student> search(@Param("term") String term, @Param("status") ActiveStatus status,
                         @Param("yearId") Long notEnrolledInYear, Pageable pageable);
}
