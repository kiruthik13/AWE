package com.awe.repository;

import com.awe.domain.entity.timer.TimerSession;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TimerSessionRepository extends JpaRepository<TimerSession, Long> {
    List<TimerSession> findByTenantIdAndActivityInstanceIdOrderBySessionStartedAtAsc(Long tenantId, Long activityInstanceId);
    Optional<TimerSession> findByTenantIdAndActivityInstanceIdAndSessionEndedAtIsNull(Long tenantId, Long activityInstanceId);
    boolean existsByTenantIdAndActivityInstanceIdAndSessionEndedAtIsNull(Long tenantId, Long activityInstanceId);
    long countByTenantIdAndSessionEndedAtIsNull(Long tenantId);
}
