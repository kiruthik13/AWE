package com.awe.repository;

import com.awe.domain.entity.activity.ActivityAttachment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ActivityAttachmentRepository extends JpaRepository<ActivityAttachment, Long> {
    List<ActivityAttachment> findByTenantIdAndActivityInstanceIdOrderByUploadedAtDesc(Long tenantId, Long activityInstanceId);
}
