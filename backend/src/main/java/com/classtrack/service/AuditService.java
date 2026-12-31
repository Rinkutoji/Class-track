package com.classtrack.service;

import com.classtrack.entity.AuditLog;
import com.classtrack.repository.AuditLogRepository;
import com.classtrack.repository.UserRepository;
import com.classtrack.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

/** Records who changed what. It joins the caller's transaction, so both save or neither does. */
@Service
public class AuditService {

    private final AuditLogRepository logs;
    private final UserRepository users;
    private final JsonMapper json;

    public AuditService(AuditLogRepository logs, UserRepository users, JsonMapper json) {
        this.logs = logs;
        this.users = users;
        this.json = json;
    }

    /** Never pass passwords or tokens in the details. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(CurrentUser actor, String action, String entityType, Long entityId,
                       Map<String, ?> details) {
        AuditLog log = new AuditLog();
        log.setActor(users.getReferenceById(actor.id()));
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setNewValue(json.writeValueAsString(details));
        logs.save(log);
    }
}
