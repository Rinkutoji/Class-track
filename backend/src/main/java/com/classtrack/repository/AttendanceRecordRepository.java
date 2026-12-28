package com.classtrack.repository;

import com.classtrack.entity.AttendanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long> {

    List<AttendanceRecord> findBySchoolClassIdAndAttendanceDate(Long classId, LocalDate attendanceDate);

    List<AttendanceRecord> findByStudentIdAndAttendanceDateBetweenOrderByAttendanceDate(
            Long studentId, LocalDate from, LocalDate to);
}
