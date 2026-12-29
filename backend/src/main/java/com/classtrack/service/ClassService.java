package com.classtrack.service;

import com.classtrack.dto.response.ClassResponse;
import com.classtrack.exception.ResourceNotFoundException;
import com.classtrack.mapper.ClassMapper;
import com.classtrack.repository.SchoolClassRepository;
import com.classtrack.security.AccessPolicy;
import com.classtrack.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ClassService {

    private final SchoolClassRepository classes;
    private final AccessPolicy access;

    public ClassService(SchoolClassRepository classes, AccessPolicy access) {
        this.classes = classes;
        this.access = access;
    }

    public ClassResponse get(CurrentUser user, Long classId) {
        access.requireClassAccess(user, classId);
        return classes.findById(classId)
                .map(ClassMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Class", classId));
    }
}
