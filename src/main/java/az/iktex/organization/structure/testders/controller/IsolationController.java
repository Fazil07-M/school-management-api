package az.iktex.organization.structure.testders.controller;

import az.iktex.organization.structure.testders.dto.response.EmployeeResponse;
import az.iktex.organization.structure.testders.dto.response.StudentResponse;
import az.iktex.organization.structure.testders.service.DepartmentIsolationService;
import az.iktex.organization.structure.testders.service.EmployeeService;
import az.iktex.organization.structure.testders.service.EnrollmentRetryService;
import az.iktex.organization.structure.testders.service.StudentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@Tag(name = "Isolation", description = "Tranzaksiya izolyasiya səviyyələrinin test olunması")
@RestController
@RequestMapping("/api/isolation")
@RequiredArgsConstructor
public class IsolationController {

    private final DepartmentIsolationService departmentIsolationService;
    private final EmployeeService employeeService;
    private final StudentService studentService;
    private final EnrollmentRetryService enrollmentRetryService;

    // READ_COMMITTED və REPEATABLE_READ səviyyələrində orta maaşı yoxlayır.
    @Operation(summary = "İzolyasiya ilə maaş hesabatı al", description = "Dəstəklənən səviyyələr: READ_COMMITTED, REPEATABLE_READ. Şöbə tapılmasa 404 (ERR-2200), yanlış səviyyə və ya parametr üçün 400 qaytarır")
    @GetMapping("/departments/{id}/salary-report")
    public ResponseEntity<?> getSalaryReport(
            @PathVariable Long id,
            @RequestParam String isolation,
            @RequestParam(defaultValue = "8000") long delayMs) {

        if (isolation.equalsIgnoreCase("READ_COMMITTED")) {
            return ResponseEntity.ok(
                    departmentIsolationService.readCommittedReport(id, delayMs));
        }

        if (isolation.equalsIgnoreCase("REPEATABLE_READ")) {
            return ResponseEntity.ok(
                    departmentIsolationService.repeatableReadReport(id, delayMs));
        }

        throw new IllegalArgumentException(
                "Unsupported isolation level: " + isolation);
    }

    // Paralel sorğularla maaşın artırılmasını yoxlayır.
    @Operation(summary = "İzolyasiya ilə işçi maaşını artır", description = "Dəstəklənən səviyyələr: READ_COMMITTED, REPEATABLE_READ. İşçi tapılmasa 404 (ERR-2300), yanlış səviyyə və ya parametr üçün 400 qaytarır")
    @PostMapping("/employees/{id}/raise")
    public ResponseEntity<EmployeeResponse> raiseSalary(
            @PathVariable Long id,
            @RequestParam BigDecimal amount,
            @RequestParam String isolation,
            @RequestParam(defaultValue = "8000") long delayMs) {

        if (isolation.equalsIgnoreCase("READ_COMMITTED")) {
            return ResponseEntity.ok(
                    employeeService.raiseSalaryReadCommitted(id, amount, delayMs));
        }

        if (isolation.equalsIgnoreCase("REPEATABLE_READ")) {
            return ResponseEntity.ok(
                    employeeService.raiseSalaryRepeatableRead(id, amount, delayMs));
        }

        throw new IllegalArgumentException(
                "Unsupported isolation level: " + isolation);
    }

    // Paralel sorğularla kurs tutumunun yoxlanılması.
    @Operation(summary = "İzolyasiya ilə tələbəni kursa yaz", description = "Dəstəklənən səviyyələr: REPEATABLE_READ, SERIALIZABLE. Tələbə/kurs tapılmasa 404 (ERR-2000/ERR-2100), yanlış səviyyə üçün 400 qaytarır")
    @PostMapping("/students/{studentId}/courses/{courseId}")
    public ResponseEntity<StudentResponse> enrollStudent(
            @PathVariable Long studentId,
            @PathVariable Long courseId,
            @RequestParam String isolation,
            @RequestParam(defaultValue = "8000") long delayMs) {

        if (isolation.equalsIgnoreCase("REPEATABLE_READ")) {
            return ResponseEntity.ok(
                    studentService.enrollWithRepeatableRead(
                            studentId, courseId, delayMs));
        }

        if (isolation.equalsIgnoreCase("SERIALIZABLE")) {
            return ResponseEntity.ok(
                    studentService.enrollWithSerializable(
                            studentId, courseId, delayMs));
        }

        throw new IllegalArgumentException(
                "Unsupported isolation level: " + isolation);
    }

    // SERIALIZABLE tranzaksiyasını maksimum 3 dəfə təkrar edir.
    @Operation(summary = "Təkrar cəhd (retry) ilə tələbəni kursa yaz", description = "SERIALIZABLE tranzaksiyasını maksimum 3 dəfə təkrarlayır. Tələbə/kurs tapılmasa 404 (ERR-2000/ERR-2100) qaytarır")
    @PostMapping("/students/{studentId}/courses/{courseId}/retry")
    public ResponseEntity<StudentResponse> enrollWithRetry(
            @PathVariable Long studentId,
            @PathVariable Long courseId,
            @RequestParam(defaultValue = "8000") long delayMs) {

        return ResponseEntity.ok(
                enrollmentRetryService.enrollWithRetry(
                        studentId, courseId, delayMs));
    }
}