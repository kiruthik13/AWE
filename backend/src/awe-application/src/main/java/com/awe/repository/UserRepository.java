package com.awe.repository;

import com.awe.domain.entity.identity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByTenantIdAndSubjectRef(Long tenantId, String subjectRef);
    Optional<User> findByTenantIdAndId(Long tenantId, Long id);
    Page<User> findByTenantId(Long tenantId, Pageable pageable);
    List<User> findByTenantIdAndIsActiveTrue(Long tenantId);
    boolean existsByTenantIdAndSubjectRef(Long tenantId, String subjectRef);
    boolean existsByTenantIdAndEmailIgnoreCase(Long tenantId, String email);
}
