package com.braincampus.classSubject.repository;

import com.braincampus.classSubject.entity.ClassSubject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface ClassSubjectRepository
        extends JpaRepository<ClassSubject, Long> {
    long countByTenantIdAndDeletedFalse(Long tenantId);

    List<ClassSubject> findAllByTenantId(Long tenantId);
    Page<ClassSubject> findAllByTenantIdAndDeletedFalse(Long tenantId, Pageable pageable);
    Page<ClassSubject> findAllBySchoolClassIdAndTenantIdAndDeletedFalse(Long classId, Long tenantId, Pageable pageable);
    Page<ClassSubject> findAllBySubjectIdAndTenantIdAndDeletedFalse(Long subjectId, Long tenantId, Pageable pageable);

    List<ClassSubject> findAllBySchoolClassIdAndTenantId(
            Long classId,
            Long tenantId
    );

    List<ClassSubject> findAllBySubjectIdAndTenantId(
            Long subjectId,
            Long tenantId
    );

    Optional<ClassSubject> findByIdAndTenantId(
            Long id,
            Long tenantId
    );

    boolean existsBySchoolClassIdAndSubjectIdAndAcademicYearAndTenantId(
            Long classId,
            Long subjectId,
            String academicYear,
            Long tenantId
    );
}
