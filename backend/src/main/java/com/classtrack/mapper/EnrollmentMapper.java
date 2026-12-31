package com.classtrack.mapper;

import com.classtrack.dto.response.EnrollmentResponse;
import com.classtrack.entity.ClassEnrollment;
import com.classtrack.entity.Student;

/** Call inside a transaction, because it reads lazy relations. */
public final class EnrollmentMapper {

    private EnrollmentMapper() {
    }

    public static EnrollmentResponse toResponse(ClassEnrollment enrollment) {
        Student student = enrollment.getStudent();
        return new EnrollmentResponse(enrollment.getId(), student.getId(), student.getStudentCode(),
                student.getUser().getFullName(), student.getUser().getStatus(),
                enrollment.getSchoolClass().getId(), enrollment.getEnrolledOn(), enrollment.getLeftOn(),
                enrollment.getStatus());
    }
}
