package com.classtrack.repository;

import java.util.Collection;
import com.classtrack.entity.TeacherSubjectAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TeacherSubjectAssignmentRepository extends JpaRepository<TeacherSubjectAssignment, Long> {

    List<TeacherSubjectAssignment> findByTeacherIdAndEndedOnIsNull(Long teacherId);

    boolean existsByClassSubjectIdAndTeacherIdAndEndedOnIsNull(Long classSubjectId, Long teacherId);

    boolean existsByClassSubjectSchoolClassIdAndTeacherIdAndEndedOnIsNull(Long classId, Long teacherId);

    List<TeacherSubjectAssignment> findByClassSubjectId(Long classSubjectId);

    List<TeacherSubjectAssignment> findByClassSubjectIdInAndEndedOnIsNull(Collection<Long> classSubjectIds);
}
