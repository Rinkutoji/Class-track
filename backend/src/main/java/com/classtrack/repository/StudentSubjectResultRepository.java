package com.classtrack.repository;

import com.classtrack.entity.StudentSubjectResult;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StudentSubjectResultRepository extends JpaRepository<StudentSubjectResult, Long> {

    List<StudentSubjectResult> findByPublicationIdAndEnrollmentId(Long publicationId, Long enrollmentId);
}
