package com.classtrack.repository;

import java.util.List;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import com.classtrack.entity.enums.ActiveStatus;
import com.classtrack.entity.Teacher;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface TeacherRepository extends JpaRepository<Teacher, Long> {

    Optional<Teacher> findByUserId(Long userId);

    boolean existsByTeacherCode(String teacherCode);

    @EntityGraph(attributePaths = "user")
    @Query("""
            select t from Teacher t
            where (lower(t.teacherCode) like lower(concat('%', :term, '%'))
                   or lower(t.user.fullName) like lower(concat('%', :term, '%')))
              and (:status is null or t.user.status = :status)
            order by t.user.fullName, t.id
            """)
    Page<Teacher> search(@Param("term") String term, @Param("status") ActiveStatus status, Pageable pageable);

    @Query("select t from Teacher t where t.user.status = com.classtrack.entity.enums.ActiveStatus.ACTIVE "
            + "order by t.user.fullName")
    List<Teacher> findActive();
}
