package com.awe.repository;

import com.awe.domain.entity.notification.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByTenantIdAndRecipientIdOrderByCreatedAtDesc(Long tenantId, Long recipientId);
    Optional<Notification> findByTenantIdAndId(Long tenantId, Long id);
    boolean existsByTenantIdAndEventKey(Long tenantId, String eventKey);
    long countByTenantIdAndRecipientIdAndChannelAndReadAtIsNull(Long tenantId, Long recipientId, String channel);
    List<Notification> findByStatusOrderByCreatedAtAsc(String status);
}
