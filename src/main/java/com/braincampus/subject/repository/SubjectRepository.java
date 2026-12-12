package com.braincampus.subject.repository;
import com.braincampus.subject.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface SubjectRepository extends JpaRepository<Subject, Long> {
    long countByTenantIdAndDeletedFalse(Long tenantId);

    List<Subject> findAllByTenantId(Long tenantId);
    Page<Subject> findAllByTenantIdAndDeletedFalse(Long tenantId, Pageable pageable);

    Optional<Subject> findByIdAndTenantId(
            Long id,
            Long tenantId
    );

    Optional<Subject> findByCodeAndTenantId(
            String code,
            Long tenantId
    );

    boolean existsByCodeAndTenantId(
            String code,
            Long tenantId
    );
}
