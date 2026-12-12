package com.braincampus.management.dashboard.service;
import com.braincampus.management.dashboard.dto.DashboardExpenseSummary;
import com.braincampus.management.dashboard.dto.DashboardFeeSummary;
import com.braincampus.management.dashboard.dto.DashboardResponse;
import com.braincampus.management.dashboard.dto.DashboardSalarySummary;
import com.braincampus.management.dashboard.dto.EntityCountsResponse;
import com.braincampus.teacher.repository.TeacherRepository;
import com.braincampus.subject.repository.SubjectRepository;
import com.braincampus.schoolClass.repository.SchoolClassRepository;
import com.braincampus.exam.repository.ExamRepository;
import com.braincampus.classSubject.repository.ClassSubjectRepository;
import com.braincampus.management.repository.ExpenseRepository;
import com.braincampus.management.repository.SalaryPaymentRepository;
import com.braincampus.management.repository.SalaryStructureRepository;
import com.braincampus.security.SecurityUtils;
import com.braincampus.student.fees.entity.StudentFee;
import com.braincampus.student.fees.repository.FeePaymentRepository;
import com.braincampus.student.fees.repository.StudentFeeRepository;
import com.braincampus.student.repository.StudentRepository;
import com.braincampus.management.staff.repository.StaffRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.HashMap;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private final StudentRepository studentRepository;
    private final StaffRepository staffRepository;
    private final TeacherRepository teacherRepository;
    private final SubjectRepository subjectRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final ExamRepository examRepository;
    private final ClassSubjectRepository classSubjectRepository;

    private final StudentFeeRepository studentFeeRepository;
    private final FeePaymentRepository feePaymentRepository;

    private final SalaryStructureRepository salaryStructureRepository;
    private final SalaryPaymentRepository salaryPaymentRepository;

    private final ExpenseRepository expenseRepository;

    public EntityCountsResponse getEntityCounts() {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        return EntityCountsResponse.builder()
                .totalStudents(studentRepository.countByTenantIdAndDeletedFalse(tenantId))
                .totalTeachers(teacherRepository.countByTenantIdAndDeletedFalse(tenantId))
                .totalSubjects(subjectRepository.countByTenantIdAndDeletedFalse(tenantId))
                .totalClasses(schoolClassRepository.countByTenantIdAndDeletedFalse(tenantId))
                .totalExams(examRepository.countByTenantIdAndDeletedFalse(tenantId))
                .totalClassSubjects(classSubjectRepository.countByTenantIdAndDeletedFalse(tenantId))
                .build();
    }

    public DashboardResponse getDashboard(
            LocalDate startDate,
            LocalDate endDate
    ) {

        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException(
                    "Start date cannot be after end date"
            );
        }

        Long tenantId = SecurityUtils.getCurrentTenantId();
        long totalStudents = studentRepository.countByTenantIdAndDeletedFalse(tenantId);
        long totalStaff = staffRepository.countByTenantIdAndDeletedFalse(tenantId);

        // =========================
        // FEES
        // =========================

        BigDecimal collected =
                feePaymentRepository
                        .findTotalCollectedBetweenDates(
                                tenantId,
                                startDate,
                                endDate
                        );

        if (collected == null) {
            collected = BigDecimal.ZERO;
        }

        List<StudentFee> fees =
                studentFeeRepository
                        .findAllByTenantId(tenantId)
                        .stream()
                        .filter(f -> !f.getDeleted())
                        .toList();

        Map<Long, BigDecimal> paidByFeeId = new HashMap<>();
        if (!fees.isEmpty()) {
            feePaymentRepository.findPaidTotalsByTenantIdAndStudentFeeIdIn(
                    tenantId,
                    fees.stream().map(StudentFee::getId).toList()
            ).forEach(row -> paidByFeeId.put((Long) row[0], (BigDecimal) row[1]));
        }

        BigDecimal totalFees =
                BigDecimal.ZERO;

        BigDecimal totalPaid =
                BigDecimal.ZERO;

        Set<Long> feeStudents =
                new HashSet<>();

        Set<Long> fullyPaidStudents =
                new HashSet<>();
        Set<Long> studentsWithPendingFees = new HashSet<>();

        for (StudentFee fee : fees) {

            totalFees =
                    totalFees.add(
                            fee.getAmount()
                    );

            Long feeStudentId = fee.getStudent().getId();
            feeStudents.add(feeStudentId);

            BigDecimal paid = paidByFeeId.getOrDefault(fee.getId(), BigDecimal.ZERO);

            totalPaid =
                    totalPaid.add(paid);
            if (paid.compareTo(fee.getAmount()) < 0) {
                studentsWithPendingFees.add(feeStudentId);
            }
        }

        /*
         * For dashboard collection:
         *
         * collected = actual payments in selected date range
         *
         * For overall fee balance:
         *
         * total fees - all payments
         */
        BigDecimal remaining =
                totalFees.subtract(totalPaid);

        if (remaining.compareTo(BigDecimal.ZERO) < 0) {
            remaining = BigDecimal.ZERO;
        }

        /*
         * Determine students whose complete fee balance is zero.
         */
        fullyPaidStudents.addAll(feeStudents);
        fullyPaidStudents.removeAll(studentsWithPendingFees);

        DashboardFeeSummary feeSummary =
                DashboardFeeSummary.builder()
                        .totalFees(totalFees)
                        .collected(collected)
                        .remaining(remaining)
                        .studentsPaid(
                                fullyPaidStudents.size()
                        )
                        .studentsPending(
                                feeStudents.size()
                                        - fullyPaidStudents.size()
                        )
                        .build();

        // =========================
        // EXPENSES
        // =========================

        BigDecimal totalExpenses =
                expenseRepository
                        .findTotalExpensesBetweenDates(
                                tenantId,
                                startDate,
                                endDate
                        );

        if (totalExpenses == null) {
            totalExpenses = BigDecimal.ZERO;
        }

        DashboardExpenseSummary expenseSummary =
                DashboardExpenseSummary.builder()
                        .totalExpenses(totalExpenses)
                        .build();

        // =========================
        // SALARY
        // =========================

        /*
         * For now salary payment is calculated
         * from actual salary payments in the period.
         */
        List<com.braincampus.management.entity.SalaryPayment>
                salaryPayments =
                salaryPaymentRepository
                        .findAllByTenantId(tenantId)
                        .stream()
                        .filter(p -> !p.getDeleted())
                        .filter(p ->
                                p.getPaymentDate() != null
                                        && !p.getPaymentDate()
                                        .isBefore(startDate)
                                        && !p.getPaymentDate()
                                        .isAfter(endDate)
                        )
                        .toList();

        BigDecimal salaryPaid =
                salaryPayments.stream()
                        .map(
                                com.braincampus.management.entity.SalaryPayment
                                        ::getAmount
                        )
                        .reduce(
                                BigDecimal.ZERO,
                                BigDecimal::add
                        );

        long staffPaid =
                salaryPayments.stream()
                        .map(p -> p.getStaff().getId())
                        .distinct()
                        .count();

        long staffPending =
                Math.max(
                        totalStaff - staffPaid,
                        0
                );

        /*
         * Salary due will be calculated from
         * active salary structures.
         */
        BigDecimal salaryDue =
                salaryStructureRepository
                        .findAllByTenantId(tenantId)
                        .stream()
                        .filter(s -> !s.getDeleted())
                        .filter(s -> Boolean.TRUE.equals(
                                s.getActive()
                        ))
                        .map(s ->
                                s.getBasicSalary()
                                        .add(s.getAllowances())
                                        .subtract(s.getDeductions())
                        )
                        .reduce(
                                BigDecimal.ZERO,
                                BigDecimal::add
                        );

        BigDecimal salaryPending =
                salaryDue.subtract(salaryPaid);

        if (salaryPending.compareTo(
                BigDecimal.ZERO
        ) < 0) {

            salaryPending = BigDecimal.ZERO;
        }

        DashboardSalarySummary salarySummary =
                DashboardSalarySummary.builder()
                        .totalDue(salaryDue)
                        .totalPaid(salaryPaid)
                        .totalPending(salaryPending)
                        .staffCount(totalStaff)
                        .staffPaid(staffPaid)
                        .staffPending(staffPending)
                        .build();

        // =========================
        // FINANCIAL SUMMARY
        // =========================

        BigDecimal netAmount =
                collected
                        .subtract(totalExpenses)
                        .subtract(salaryPaid);

        return DashboardResponse.builder()
                .totalStudents(totalStudents)
                .totalStaff(totalStaff)
                .fees(feeSummary)
                .salary(salarySummary)
                .expenses(expenseSummary)
                .totalIncome(collected)
                .totalExpenses(
                        totalExpenses.add(salaryPaid)
                )
                .netAmount(netAmount)
                .build();
    }
}
