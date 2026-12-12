package com.braincampus.exam.repository;
import com.braincampus.exam.entity.StudentResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.List;
import java.util.Optional;

public interface StudentResultRepository
        extends JpaRepository<StudentResult, Long> {

    List<StudentResult> findAllByTenantId(Long tenantId);

    List<StudentResult> findAllByStudentIdAndTenantId(
            Long studentId,
            Long tenantId
    );

    @Query("""
            SELECT r FROM StudentResult r
            WHERE r.student.id = :studentId
            AND r.tenant.id = :tenantId
            AND r.examSubject.exam.id = :examId
            AND r.deleted = false
            """)
    @EntityGraph(attributePaths = {"examSubject", "examSubject.classSubject", "examSubject.classSubject.subject"})
    List<StudentResult> findReportCardResults(
            @Param("studentId") Long studentId,
            @Param("tenantId") Long tenantId,
            @Param("examId") Long examId
    );

    List<StudentResult> findAllByExamSubjectIdAndTenantId(
            Long examSubjectId,
            Long tenantId
    );

    Optional<StudentResult> findByIdAndTenantId(
            Long id,
            Long tenantId
    );

    Optional<StudentResult> findByStudentIdAndExamSubjectIdAndTenantId(
            Long studentId,
            Long examSubjectId,
            Long tenantId
    );

    boolean existsByStudentIdAndExamSubjectIdAndTenantId(
            Long studentId,
            Long examSubjectId,
            Long tenantId
    );
}
