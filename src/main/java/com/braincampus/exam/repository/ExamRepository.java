package com.braincampus.exam.repository;
import com.braincampus.exam.entity.Exam;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface ExamRepository extends JpaRepository<Exam, Long> {
    long countByTenantIdAndDeletedFalse(Long tenantId);

    List<Exam> findAllByTenantId(Long tenantId);
    Page<Exam> findAllByTenantIdAndDeletedFalse(Long tenantId, Pageable pageable);
    Page<Exam> findAllBySchoolClassIdAndTenantIdAndDeletedFalse(Long classId, Long tenantId, Pageable pageable);

    List<Exam> findAllBySchoolClassIdAndTenantId(
            Long classId,
            Long tenantId
    );

    Optional<Exam> findByIdAndTenantId(
            Long id,
            Long tenantId
    );

    boolean existsBySchoolClassIdAndNameAndAcademicYearAndTenantId(
            Long classId,
            String name,
            String academicYear,
            Long tenantId
    );
}
