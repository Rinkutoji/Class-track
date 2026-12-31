package com.classtrack.controller;

import com.classtrack.dto.common.ApiResponse;
import com.classtrack.dto.request.AcademicYearRequest;
import com.classtrack.dto.request.AcademicYearStatusRequest;
import com.classtrack.dto.response.AcademicYearResponse;
import com.classtrack.security.CurrentUser;
import com.classtrack.service.AcademicYearService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Academic years")
@RestController
@RequestMapping("/api/v1/academic-years")
public class AcademicYearController {

    private final AcademicYearService years;

    public AcademicYearController(AcademicYearService years) {
        this.years = years;
    }

    @GetMapping
    public ApiResponse<List<AcademicYearResponse>> list() {
        return ApiResponse.ok(years.list());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AcademicYearResponse> create(@AuthenticationPrincipal CurrentUser user,
                                                    @Valid @RequestBody AcademicYearRequest request) {
        return ApiResponse.ok(years.create(user, request));
    }

    @PutMapping("/{id}")
    public ApiResponse<AcademicYearResponse> update(@AuthenticationPrincipal CurrentUser user,
                                                    @PathVariable Long id,
                                                    @Valid @RequestBody AcademicYearRequest request) {
        return ApiResponse.ok(years.update(user, id, request));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<AcademicYearResponse> setStatus(@AuthenticationPrincipal CurrentUser user,
                                                       @PathVariable Long id,
                                                       @Valid @RequestBody AcademicYearStatusRequest request) {
        return ApiResponse.ok(years.setStatus(user, id, request.status()));
    }
}
