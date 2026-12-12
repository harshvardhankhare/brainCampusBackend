package com.braincampus.schoolClass.repository;

import com.braincampus.schoolClass.entity.SchoolClass;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface SchoolClassRepository extends JpaRepository<SchoolClass, Long> {
    long countByTenantIdAndDeletedFalse(Long tenantId);

    List<SchoolClass> findAllByTenantId(Long tenantId);
    Page<SchoolClass> findAllByTenantIdAndDeletedFalse(Long tenantId, Pageable pageable);
    Page<SchoolClass> findAllByAcademicYearAndTenantIdAndDeletedFalse(String academicYear, Long tenantId, Pageable pageable);

    List<SchoolClass> findAllByAcademicYearAndTenantId(
            String academicYear,
            Long tenantId
    );

    Optional<SchoolClass> findByIdAndTenantId(
            Long id,
            Long tenantId
    );

    Optional<SchoolClass> findByNameAndSectionAndAcademicYearAndTenantId(
            String name,
            String section,
            String academicYear,
            Long tenantId
    );

    boolean existsByNameAndSectionAndAcademicYearAndTenantId(
            String name,
            String section,
            String academicYear,
            Long tenantId
    );
}
