package com.classtrack.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

/** The full list of teachers for a class subject. Teachers left out stop teaching it. */
public record SubjectTeachersRequest(@NotNull @Size(max = 10) Set<@NotNull Long> teacherIds) {
}
