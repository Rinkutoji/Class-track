package com.classtrack.mapper;

import com.classtrack.dto.response.TeacherResponse;
import com.classtrack.entity.Teacher;

/** Call inside a transaction, because it reads the lazy user relation. */
public final class TeacherMapper {

    private TeacherMapper() {
    }

    public static TeacherResponse toResponse(Teacher teacher) {
        return new TeacherResponse(teacher.getId(), UserMapper.toResponse(teacher.getUser()),
                teacher.getTeacherCode(), teacher.getSpecialization());
    }
}
