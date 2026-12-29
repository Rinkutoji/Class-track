package com.classtrack.service;

import com.classtrack.dto.response.StudentResponse;
import com.classtrack.exception.ResourceNotFoundException;
import com.classtrack.mapper.StudentMapper;
import com.classtrack.repository.StudentRepository;
import com.classtrack.security.AccessPolicy;
import com.classtrack.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class StudentService {

    private final StudentRepository students;
    private final AccessPolicy access;

    public StudentService(StudentRepository students, AccessPolicy access) {
        this.students = students;
        this.access = access;
    }

    public StudentResponse get(CurrentUser user, Long studentId) {
        access.requireStudentAccess(user, studentId);
        return students.findById(studentId)
                .map(StudentMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Student", studentId));
    }
}
