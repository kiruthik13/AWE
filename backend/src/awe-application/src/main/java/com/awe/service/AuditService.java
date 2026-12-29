package com.awe.service;

import com.awe.domain.entity.audit.AuditLog;
import com.awe.repository.AuditLogRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;

@Service
public class AuditService {
    private final AuditLogRepository auditLogRepo;
    private final ObjectMapper objectMapper;

    public AuditService(AuditLogRepository auditLogRepo, ObjectMapper objectMapper) {
        this.auditLogRepo = auditLogRepo;
        this.objectMapper = objectMapper;
    }

    public void record(Long tenantId, String tableName, Long recordId, String actionType,
                       String eventType, Object oldData, Object newData, Long performedBy, String reason) {
        AuditLog log = new AuditLog();
        log.setTenantId(tenantId);
        log.setTableName(tableName);
        log.setRecordId(recordId);
        log.setActionType(actionType);
        log.setEventType(eventType);
        log.setReason(reason);
        log.setOldData(toJson(oldData));
        log.setNewData(toJson(newData));
        log.setPerformedBy(performedBy);
        log.setPerformedAt(OffsetDateTime.now());
        auditLogRepo.save(log);
    }

    private String toJson(Object value) {
        if (value == null) return null;
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return null;
        }
    }
}
