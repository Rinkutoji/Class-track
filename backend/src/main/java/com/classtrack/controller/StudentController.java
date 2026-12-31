package com.classtrack.controller;

import com.classtrack.dto.common.ApiResponse;
import com.classtrack.dto.request.StudentCreateRequest;
import com.classtrack.dto.request.StudentUpdateRequest;
import com.classtrack.dto.response.StudentResponse;
import com.classtrack.entity.enums.ActiveStatus;
import com.classtrack.security.CurrentUser;
import com.classtrack.service.StudentService;
import com.classtrack.util.Paging;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Students")
@RestController
@RequestMapping("/api/v1/students")
public class StudentController {

    private final StudentService students;

    public StudentController(StudentService students) {
        this.students = students;
    }

    @GetMapping
    public ApiResponse<List<StudentResponse>> search(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(required = false) ActiveStatus status,
            @RequestParam(required = false) Long notEnrolledInYear,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Paging.response(students.search(q, status, notEnrolledInYear, Paging.of(page, size)));
    }

    @GetMapping("/{id}")
    public ApiResponse<StudentResponse> get(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return ApiResponse.ok(students.get(user, id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<StudentResponse> create(@AuthenticationPrincipal CurrentUser user,
                                               @Valid @RequestBody StudentCreateRequest request) {
        return ApiResponse.ok(students.create(user, request));
    }

    @PutMapping("/{id}")
    public ApiResponse<StudentResponse> update(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id,
                                               @Valid @RequestBody StudentUpdateRequest request) {
        return ApiResponse.ok(students.update(user, id, request));
    }
}
