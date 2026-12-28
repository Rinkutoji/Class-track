package com.classtrack.repository;

import com.classtrack.entity.ClassTeacher;
import com.classtrack.entity.enums.ClassTeacherRole;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ClassTeacherRepository extends JpaRepository<ClassTeacher, Long> {

    List<ClassTeacher> findByTeacherId(Long teacherId);

    boolean existsBySchoolClassIdAndTeacherId(Long classId, Long teacherId);

    boolean existsBySchoolClassIdAndTeacherIdAndRole(Long classId, Long teacherId, ClassTeacherRole role);
}
