package com.awe.repository;

import com.awe.domain.entity.notification.NotificationLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long> {
    List<NotificationLog> findByTenantIdAndNotificationIdOrderByAttemptNoAsc(Long tenantId, Long notificationId);
    long countByTenantIdAndNotificationId(Long tenantId, Long notificationId);
}
