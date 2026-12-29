package com.awe.repository;

import com.awe.domain.entity.activity.ActivityReview;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ActivityReviewRepository extends JpaRepository<ActivityReview, Long> {
    List<ActivityReview> findByTenantIdAndActivityInstanceIdOrderByAttemptNoAsc(Long tenantId, Long activityInstanceId);
    Optional<ActivityReview> findByTenantIdAndIdAndActivityInstanceId(Long tenantId, Long id, Long activityInstanceId);
    Optional<ActivityReview> findTopByTenantIdAndActivityInstanceIdOrderByAttemptNoDesc(Long tenantId, Long activityInstanceId);
}
