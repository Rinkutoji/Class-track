package com.classtrack.controller;

import com.classtrack.dto.request.ClassSubjectRequest;
import com.classtrack.dto.request.ClassSubjectUpdateRequest;
import com.classtrack.dto.request.SubjectTeachersRequest;
import com.classtrack.dto.response.ApiResponse;
import com.classtrack.dto.response.ClassSubjectResponse;
import com.classtrack.dto.response.TeacherOption;
import com.classtrack.dto.response.TeachingResponse;
import com.classtrack.security.CurrentUser;
import com.classtrack.service.ClassSubjectService;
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

@Tag(name = "Class subjects")
@RestController
@RequestMapping("/api/v1")
public class ClassSubjectController {

    private final ClassSubjectService classSubjects;

    public ClassSubjectController(ClassSubjectService classSubjects) {
        this.classSubjects = classSubjects;
    }

    @GetMapping("/class-subjects")
    public ApiResponse<List<ClassSubjectResponse>> list(@AuthenticationPrincipal CurrentUser user,
                                                        @RequestParam Long classId) {
        return ApiResponse.ok(classSubjects.list(user, classId));
    }

    @GetMapping("/class-subjects/{id}")
    public ApiResponse<ClassSubjectResponse> get(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return ApiResponse.ok(classSubjects.get(user, id));
    }

    @PostMapping("/class-subjects")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ClassSubjectResponse> add(@AuthenticationPrincipal CurrentUser user,
                                                 @Valid @RequestBody ClassSubjectRequest request) {
        return ApiResponse.ok(classSubjects.add(user, request));
    }

    @PutMapping("/class-subjects/{id}")
    public ApiResponse<ClassSubjectResponse> update(@AuthenticationPrincipal CurrentUser user,
                                                    @PathVariable Long id,
                                                    @Valid @RequestBody ClassSubjectUpdateRequest request) {
        return ApiResponse.ok(classSubjects.update(user, id, request));
    }

    @PutMapping("/class-subjects/{id}/teachers")
    public ApiResponse<ClassSubjectResponse> setTeachers(@AuthenticationPrincipal CurrentUser user,
                                                         @PathVariable Long id,
                                                         @Valid @RequestBody SubjectTeachersRequest request) {
        return ApiResponse.ok(classSubjects.setTeachers(user, id, request.teacherIds()));
    }

    @GetMapping("/teaching")
    public ApiResponse<TeachingResponse> teaching(@AuthenticationPrincipal CurrentUser user) {
        return ApiResponse.ok(classSubjects.teaching(user));
    }

    @GetMapping("/teaching/teacher-options")
    public ApiResponse<List<TeacherOption>> teacherOptions() {
        return ApiResponse.ok(classSubjects.teacherOptions());
    }
}
