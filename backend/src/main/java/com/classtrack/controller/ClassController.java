package com.classtrack.controller;

import com.classtrack.dto.common.ApiResponse;
import com.classtrack.dto.request.ClassRequest;
import com.classtrack.dto.request.ClassUpdateRequest;
import com.classtrack.dto.request.EnrollRequest;
import com.classtrack.dto.request.EnrollmentChangeRequest;
import com.classtrack.dto.request.HomeroomRequest;
import com.classtrack.dto.response.ClassResponse;
import com.classtrack.dto.response.EnrollmentResponse;
import com.classtrack.security.CurrentUser;
import com.classtrack.service.ClassService;
import com.classtrack.service.EnrollmentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Classes")
@RestController
@RequestMapping("/api/v1")
public class ClassController {

    private final ClassService classes;
    private final EnrollmentService enrollments;

    public ClassController(ClassService classes, EnrollmentService enrollments) {
        this.classes = classes;
        this.enrollments = enrollments;
    }

    @GetMapping("/classes")
    public ApiResponse<List<ClassResponse>> list(@RequestParam Long academicYearId) {
        return ApiResponse.ok(classes.list(academicYearId));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @GetMapping("/classes/{id}")
    public ApiResponse<ClassResponse> get(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return ApiResponse.ok(classes.get(user, id));
    }

    @PostMapping("/classes")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ClassResponse> create(@AuthenticationPrincipal CurrentUser user,
                                             @Valid @RequestBody ClassRequest request) {
        return ApiResponse.ok(classes.create(user, request));
    }

    @PutMapping("/classes/{id}")
    public ApiResponse<ClassResponse> update(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id,
                                             @Valid @RequestBody ClassUpdateRequest request) {
        return ApiResponse.ok(classes.update(user, id, request));
    }

    @PutMapping("/classes/{id}/homeroom")
    public ApiResponse<ClassResponse> setHomeroom(@AuthenticationPrincipal CurrentUser user,
                                                  @PathVariable Long id,
                                                  @Valid @RequestBody HomeroomRequest request) {
        return ApiResponse.ok(classes.setHomeroom(user, id, request.teacherId()));
    }

    @GetMapping("/classes/{id}/enrollments")
    public ApiResponse<List<EnrollmentResponse>> enrollments(@PathVariable Long id) {
        return ApiResponse.ok(enrollments.list(id));
    }

    @PostMapping("/classes/{id}/enrollments")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<EnrollmentResponse> enroll(@AuthenticationPrincipal CurrentUser user,
                                                  @PathVariable Long id,
                                                  @Valid @RequestBody EnrollRequest request) {
        return ApiResponse.ok(enrollments.enroll(user, id, request));
    }

    @PatchMapping("/enrollments/{id}")
    public ApiResponse<EnrollmentResponse> endEnrollment(@AuthenticationPrincipal CurrentUser user,
                                                         @PathVariable Long id,
                                                         @Valid @RequestBody EnrollmentChangeRequest request) {
        return ApiResponse.ok(enrollments.end(user, id, request));
    }
}
