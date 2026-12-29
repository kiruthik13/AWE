package com.awe.repository;

import com.awe.domain.entity.activity.ActivityUpdate;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ActivityUpdateRepository extends JpaRepository<ActivityUpdate, Long> {
    List<ActivityUpdate> findByTenantIdAndActivityInstanceIdOrderByCreatedAtAsc(Long tenantId, Long activityInstanceId);
    Optional<ActivityUpdate> findByTenantIdAndIdAndActivityInstanceId(Long tenantId, Long id, Long activityInstanceId);
    long countByTenantIdAndActivityInstanceIdAndUpdateTypeAndResolvedAtIsNull(Long tenantId, Long activityInstanceId, String updateType);
}
