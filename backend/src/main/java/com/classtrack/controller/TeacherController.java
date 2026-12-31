package com.classtrack.controller;

import com.classtrack.dto.common.ApiResponse;
import com.classtrack.dto.request.TeacherCreateRequest;
import com.classtrack.dto.request.TeacherUpdateRequest;
import com.classtrack.dto.response.TeacherResponse;
import com.classtrack.entity.enums.ActiveStatus;
import com.classtrack.security.CurrentUser;
import com.classtrack.service.TeacherService;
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

@Tag(name = "Teachers")
@RestController
@RequestMapping("/api/v1/teachers")
public class TeacherController {

    private final TeacherService teachers;

    public TeacherController(TeacherService teachers) {
        this.teachers = teachers;
    }

    @GetMapping
    public ApiResponse<List<TeacherResponse>> search(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(required = false) ActiveStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Paging.response(teachers.search(q, status, Paging.of(page, size)));
    }

    @GetMapping("/{id}")
    public ApiResponse<TeacherResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(teachers.get(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<TeacherResponse> create(@AuthenticationPrincipal CurrentUser user,
                                               @Valid @RequestBody TeacherCreateRequest request) {
        return ApiResponse.ok(teachers.create(user, request));
    }

    @PutMapping("/{id}")
    public ApiResponse<TeacherResponse> update(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id,
                                               @Valid @RequestBody TeacherUpdateRequest request) {
        return ApiResponse.ok(teachers.update(user, id, request));
    }
}
