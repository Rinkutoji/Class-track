package com.classtrack.repository;

import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;
import java.util.Collection;
import com.classtrack.entity.ClassTeacher;
import com.classtrack.entity.enums.ClassTeacherRole;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ClassTeacherRepository extends JpaRepository<ClassTeacher, Long> {

    List<ClassTeacher> findByTeacherId(Long teacherId);

    boolean existsBySchoolClassIdAndTeacherId(Long classId, Long teacherId);

    boolean existsBySchoolClassIdAndTeacherIdAndRole(Long classId, Long teacherId, ClassTeacherRole role);

    Optional<ClassTeacher> findBySchoolClassIdAndTeacherId(Long classId, Long teacherId);

    Optional<ClassTeacher> findBySchoolClassIdAndRole(Long classId, ClassTeacherRole role);

    @Query("""
            select ct from ClassTeacher ct
              join fetch ct.teacher t
              join fetch t.user
            where ct.schoolClass.id in :classIds
              and ct.role = com.classtrack.entity.enums.ClassTeacherRole.HOMEROOM
            """)
    List<ClassTeacher> findHomerooms(@Param("classIds") Collection<Long> classIds);

    List<ClassTeacher> findByTeacherIdAndRole(Long teacherId, ClassTeacherRole role);
}
