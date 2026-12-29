package com.awe.repository;

import com.awe.domain.entity.audit.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    Page<AuditLog> findByTenantIdOrderByPerformedAtDesc(Long tenantId, Pageable pageable);
    Page<AuditLog> findByTenantIdAndTableNameOrderByPerformedAtDesc(Long tenantId, String tableName, Pageable pageable);
}
