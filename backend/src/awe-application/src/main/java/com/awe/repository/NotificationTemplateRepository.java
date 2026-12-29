package com.awe.repository;

import com.awe.domain.entity.notification.NotificationTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface NotificationTemplateRepository extends JpaRepository<NotificationTemplate, Long> {
    List<NotificationTemplate> findByTenantIdOrderByCodeAsc(Long tenantId);
    Optional<NotificationTemplate> findByTenantIdAndCodeIgnoreCaseAndChannelIgnoreCase(Long tenantId, String code, String channel);
}
