package com.classtrack.mapper;

import com.classtrack.dto.response.StudentResponse;
import com.classtrack.entity.Student;

import java.util.List;

/** Call inside a transaction, because it reads the lazy user relation. */
public final class StudentMapper {

    private StudentMapper() {
    }

    public static StudentResponse toResponse(Student student, List<String> activeClasses) {
        return new StudentResponse(student.getId(), UserMapper.toResponse(student.getUser()),
                student.getStudentCode(), student.getGender(), student.getDateOfBirth(),
                student.getGuardianName(), student.getGuardianPhone(), student.getAddress(), activeClasses);
    }
}
