package com.braincampus.student.service;

import com.braincampus.academicYear.entity.StudentEnrollment;
import com.braincampus.academicYear.repository.StudentEnrollmentRepository;
import com.braincampus.common.enums.RoleType;
import com.braincampus.exception.DuplicateResourceException;
import com.braincampus.exception.ForbiddenException;
import com.braincampus.exception.ResourceNotFoundException;
import com.braincampus.schoolClass.entity.SchoolClass;
import com.braincampus.schoolClass.repository.SchoolClassRepository;
import com.braincampus.security.SecurityUtils;
import com.braincampus.student.dto.PageResponse;
import com.braincampus.student.dto.StudentRequest;
import com.braincampus.student.dto.StudentResponse;
import com.braincampus.student.entity.Student;
import com.braincampus.student.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.braincampus.config.RedisCacheConfig.STUDENT_CACHE;
import static com.braincampus.config.RedisCacheConfig.STUDENT_ME_CACHE;

@Service
@RequiredArgsConstructor
@Transactional
public class StudentService {

    // SpEL fragments: every cache key is prefixed with the tenant id
    // so one school can never read another school's cached data.
    private static final String TENANT =
            "T(com.braincampus.security.SecurityUtils).getCurrentTenantId()";
    private static final String CURRENT_EMAIL =
            "T(com.braincampus.security.SecurityUtils).getCurrentUser().getUser().getEmail()"
                    + ".toLowerCase()";

    private final StudentRepository studentRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final StudentEnrollmentRepository enrollmentRepository;

    public StudentResponse create(StudentRequest request) {

        Long tenantId = SecurityUtils.getCurrentTenantId();

        if (studentRepository.existsByRoleNumberAndTenantId(
                request.getRoleNumber(),
                tenantId
        )) {
            throw new DuplicateResourceException("Role number already exists");
        }

        SchoolClass schoolClass = schoolClassRepository
                .findByIdAndTenantId(request.getClassId(), tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Class not found"));

        Student student = new Student();

        student.setRoleNumber(request.getRoleNumber());
        student.setFirstName(request.getFirstName());
        student.setLastName(request.getLastName());
        student.setEmail(request.getEmail());
        student.setPhone(request.getPhone());
        student.setDateOfBirth(request.getDateOfBirth());
        student.setAddress(request.getAddress());
        student.setParentName(request.getParentName());
        student.setParentPhone(request.getParentPhone());
        student.setActive(true);
        student.setSchoolClass(schoolClass);
        student.setTenant(SecurityUtils.getCurrentUser().getUser().getTenant());

        student = studentRepository.save(student);

        return mapToResponse(student);
    }

    @Transactional(readOnly = true)
    public PageResponse<StudentResponse> getAll(
            Long classId,
            String academicYear,
            Pageable pageable
    ) {
        // Paged/filtered lists are intentionally not cached:
        // the key space (class x year x page x sort) is large and
        // invalidation would be noisy. See notes if you want to add it.
        Long tenantId = SecurityUtils.getCurrentTenantId();

        if (classId != null || academicYear != null) {
            Page<StudentEnrollment> enrollmentPage = enrollmentRepository.findAllByFilters(
                    tenantId,
                    classId,
                    academicYear,
                    pageable
            );
            Page<StudentResponse> responsePage = enrollmentPage.map(
                    enrollment -> mapToResponse(enrollment.getStudent(), enrollment)
            );
            return PageResponse.from(responsePage);
        }

        Page<Student> studentPage = studentRepository.findAllByTenantId(tenantId, pageable);
        Page<StudentResponse> responsePage = studentPage.map(this::mapToResponse);

        return PageResponse.from(responsePage);
    }

    private StudentResponse mapToResponse(Student student) {
        return mapToResponse(student, null);
    }

    private StudentResponse mapToResponse(Student student, StudentEnrollment enrollment) {
        SchoolClass schoolClass = enrollment == null
                ? student.getSchoolClass()
                : enrollment.getSchoolClass();
        return StudentResponse.builder()
                .id(student.getId())
                .roleNumber(student.getRoleNumber())
                .firstName(student.getFirstName())
                .lastName(student.getLastName())
                .email(student.getEmail())
                .phone(student.getPhone())
                .dateOfBirth(student.getDateOfBirth())
                .address(student.getAddress())
                .parentName(student.getParentName())
                .parentPhone(student.getParentPhone())
                .active(student.getActive())
                .schoolCode(student.getTenant().getSchoolCode())
                .classId(schoolClass.getId())
                .className(schoolClass.getName())
                .section(schoolClass.getSection())
                .academicYear(enrollment == null
                        ? schoolClass.getAcademicYear()
                        : enrollment.getAcademicYear().getName())
                .build();
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = STUDENT_CACHE, key = TENANT + " + ':' + #id")
    public StudentResponse getById(Long id) {

        Long tenantId = SecurityUtils.getCurrentTenantId();

        Student student = studentRepository
                .findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        return mapToResponse(student);
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = STUDENT_ME_CACHE, key = TENANT + " + ':' + " + CURRENT_EMAIL)
    public StudentResponse getCurrentStudentDetails() {
        var currentUser = SecurityUtils.getCurrentUser().getUser();
        if (currentUser.getRole().getName() != RoleType.STUDENT) {
            throw new ForbiddenException("This endpoint is only available to student accounts");
        }

        Student student = studentRepository
                .findFirstByTenant_IdAndEmailIgnoreCaseAndActiveTrue(
                        currentUser.getTenant().getId(), currentUser.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("Student record not found for this account"));

        return mapToResponse(student);
    }

    @Caching(evict = {
            @CacheEvict(cacheNames = STUDENT_CACHE, key = TENANT + " + ':' + #id"),
            // "my details" is keyed by email, which may change on update
            @CacheEvict(cacheNames = STUDENT_ME_CACHE, allEntries = true)
    })
    public StudentResponse update(
            Long id,
            StudentRequest request
    ) {

        Long tenantId = SecurityUtils.getCurrentTenantId();

        Student student = studentRepository
                .findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        if (!student.getRoleNumber().equals(request.getRoleNumber())
                && studentRepository.existsByRoleNumberAndTenantId(
                request.getRoleNumber(),
                tenantId
        )) {
            throw new DuplicateResourceException("Role number already exists");
        }

        SchoolClass schoolClass = schoolClassRepository
                .findByIdAndTenantId(request.getClassId(), tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Class not found"));

        student.setRoleNumber(request.getRoleNumber());
        student.setFirstName(request.getFirstName());
        student.setLastName(request.getLastName());
        student.setEmail(request.getEmail());
        student.setPhone(request.getPhone());
        student.setDateOfBirth(request.getDateOfBirth());
        student.setAddress(request.getAddress());
        student.setParentName(request.getParentName());
        student.setParentPhone(request.getParentPhone());
        student.setSchoolClass(schoolClass);
        student = studentRepository.save(student);

        return mapToResponse(student);
    }

    @Caching(evict = {
            @CacheEvict(cacheNames = STUDENT_CACHE, key = TENANT + " + ':' + #id"),
            @CacheEvict(cacheNames = STUDENT_ME_CACHE, allEntries = true)
    })
    public void delete(Long id) {

        Long tenantId = SecurityUtils.getCurrentTenantId();

        Student student = studentRepository
                .findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        studentRepository.delete(student);
    }
}