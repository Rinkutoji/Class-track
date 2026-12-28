package com.classtrack.repository;

import com.classtrack.entity.AttendanceRequest;
import com.classtrack.entity.enums.RequestStatus;
import com.classtrack.entity.enums.RequestType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.Collection;

public interface AttendanceRequestRepository extends JpaRepository<AttendanceRequest, Long> {

    Page<AttendanceRequest> findBySchoolClassIdAndStatus(Long classId, RequestStatus status, Pageable pageable);

    Page<AttendanceRequest> findByStudentId(Long studentId, Pageable pageable);

    @Query("""
            select count(r) > 0 from AttendanceRequest r
            where r.student.id = :studentId and r.requestType = :type and r.status in :statuses
              and r.startDate <= :endDate and r.endDate >= :startDate
            """)
    boolean existsOverlapping(@Param("studentId") Long studentId, @Param("type") RequestType type,
            @Param("statuses") Collection<RequestStatus> statuses,
            @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);
}
