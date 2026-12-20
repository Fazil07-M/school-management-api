package az.iktex.organization.structure.testders.controller;

import az.iktex.organization.structure.testders.dto.request.EmployeeRequest;
import az.iktex.organization.structure.testders.dto.request.EmployeeTransferRequest;
import az.iktex.organization.structure.testders.dto.response.EmployeeResponse;
import az.iktex.organization.structure.testders.service.EmployeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@Tag(name = "Employee", description = "İşçilərin idarə olunması")
@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService employeeService;

    // Yeni işçi yaradır.
    @Operation(summary = "Yeni işçi yarat", description = "Validasiya xətası olarsa 400 (ERR-1000), şöbə tapılmasa 404 (ERR-2200), işçi artıq mövcuddursa 409 (ERR-2301) qaytarır")
    @PostMapping
    public ResponseEntity<EmployeeResponse> createEmployee(
            @Valid @RequestBody EmployeeRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(employeeService.createEmployee(request));
    }

    // ID üzrə işçini tapır.
    @Operation(summary = "İşçini ID ilə tap", description = "Tapılmasa 404 (ERR-2300) qaytarır")
    @GetMapping("/{id}")
    public ResponseEntity<EmployeeResponse> getEmployeeById(
            @PathVariable Long id) {

        return ResponseEntity.ok(employeeService.getEmployeeById(id));
    }

    // Bütün işçiləri qaytarır.
    @Operation(summary = "Bütün işçiləri gətir", description = "Sistemdəki bütün işçilərin siyahısını qaytarır")
    @GetMapping
    public ResponseEntity<List<EmployeeResponse>> getAllEmployees() {

        return ResponseEntity.ok(employeeService.getAllEmployees());
    }

    // Müəyyən şöbənin işçilərini qaytarır.
    @Operation(summary = "Şöbənin işçilərini gətir", description = "Şöbə tapılmasa 404 (ERR-2200) qaytarır")
    @GetMapping("/department/{departmentId}")
    public ResponseEntity<List<EmployeeResponse>> getEmployeesByDepartment(
            @PathVariable Long departmentId) {

        return ResponseEntity.ok(
                employeeService.getEmployeesByDepartment(departmentId));
    }

    // Maaş aralığına görə işçiləri tapır.
    @Operation(summary = "Maaş aralığına görə işçiləri tap", description = "Minimum maaş maksimumdan böyükdürsə 400 (ERR-2302), parametr çatışmırsa 400 (ERR-1004) qaytarır")
    @GetMapping("/salary-range")
    public ResponseEntity<List<EmployeeResponse>> getEmployeesBySalaryRange(
            @RequestParam BigDecimal minSalary,
            @RequestParam BigDecimal maxSalary) {

        return ResponseEntity.ok(
                employeeService.getEmployeesBySalaryRange(
                        minSalary, maxSalary));
    }

    // Bütün işçilərin orta maaşını qaytarır.
    @Operation(summary = "Orta maaşı hesabla", description = "Bütün işçilərin orta maaşını qaytarır")
    @GetMapping("/average-salary")
    public ResponseEntity<BigDecimal> getAverageSalary() {

        return ResponseEntity.ok(employeeService.getAverageSalary());
    }

    // İşçi məlumatlarını yeniləyir.
    @Operation(summary = "İşçi məlumatlarını yenilə", description = "Validasiya xətası olarsa 400 (ERR-1000), işçi tapılmasa 404 (ERR-2300), şöbə tapılmasa 404 (ERR-2200) qaytarır")
    @PutMapping("/{id}")
    public ResponseEntity<EmployeeResponse> updateEmployee(
            @PathVariable Long id,
            @Valid @RequestBody EmployeeRequest request) {

        return ResponseEntity.ok(
                employeeService.updateEmployee(id, request));
    }

    // İşçini silir.
    @Operation(summary = "İşçini sil", description = "Tapılmasa 404 (ERR-2300) qaytarır")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEmployee(@PathVariable Long id) {

        employeeService.deleteEmployee(id);

        return ResponseEntity.noContent().build();
    }

    // İşçini başqa şöbəyə keçirir və maaşını artırır.
    @Operation(summary = "İşçini başqa şöbəyə keçir", description = "Validasiya xətası olarsa 400 (ERR-1000), işçi tapılmasa 404 (ERR-2300), yeni şöbə tapılmasa 404 (ERR-2200) qaytarır")
    @PostMapping("/{id}/transfer")
    public ResponseEntity<Void> transferEmployee(
            @PathVariable Long id,
            @Valid @RequestBody EmployeeTransferRequest request) {

        employeeService.transfer(
                id,
                request.departmentId(),
                request.raisePercent()
        );

        return ResponseEntity.noContent().build();
    }
}