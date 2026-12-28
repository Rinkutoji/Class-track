package com.classtrack.repository;

import com.classtrack.entity.Subject;
import com.classtrack.entity.enums.ActiveStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SubjectRepository extends JpaRepository<Subject, Long> {

    boolean existsByCodeIgnoreCase(String code);

    @Query("""
            select s from Subject s
            where (:status is null or s.status = :status)
              and (:term is null
                   or lower(s.code) like lower(concat('%', :term, '%'))
                   or lower(s.name) like lower(concat('%', :term, '%')))
            """)
    Page<Subject> search(@Param("term") String term, @Param("status") ActiveStatus status, Pageable pageable);
}
