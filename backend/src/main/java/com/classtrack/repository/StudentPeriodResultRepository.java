package com.classtrack.repository;

import com.classtrack.entity.StudentPeriodResult;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StudentPeriodResultRepository extends JpaRepository<StudentPeriodResult, Long> {

    List<StudentPeriodResult> findByPublicationIdOrderByClassRank(Long publicationId);
}
