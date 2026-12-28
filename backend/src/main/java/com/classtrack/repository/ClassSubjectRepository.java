package com.classtrack.repository;

import com.classtrack.entity.ClassSubject;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ClassSubjectRepository extends JpaRepository<ClassSubject, Long> {

    List<ClassSubject> findBySchoolClassId(Long classId);

    boolean existsBySchoolClassIdAndSubjectId(Long classId, Long subjectId);
}
