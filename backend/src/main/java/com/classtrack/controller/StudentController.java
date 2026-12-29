package com.classtrack.controller;

import com.classtrack.dto.common.ApiResponse;
import com.classtrack.dto.response.StudentResponse;
import com.classtrack.security.CurrentUser;
import com.classtrack.service.StudentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Students")
@RestController
@RequestMapping("/api/v1/students")
public class StudentController {

    private final StudentService students;

    public StudentController(StudentService students) {
        this.students = students;
    }

    @GetMapping("/{id}")
    public ApiResponse<StudentResponse> get(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return ApiResponse.ok(students.get(user, id));
    }
}
