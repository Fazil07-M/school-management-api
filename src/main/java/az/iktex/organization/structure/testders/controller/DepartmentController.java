package az.iktex.organization.structure.testders.controller;

import az.iktex.organization.structure.testders.dto.request.DepartmentRequest;
import az.iktex.organization.structure.testders.dto.response.DepartmentResponse;
import az.iktex.organization.structure.testders.entity.Department;
import az.iktex.organization.structure.testders.mapper.DepartmentMapper;
import az.iktex.organization.structure.testders.service.DepartmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Department", description = "Şöbələrin idarə olunması")
@RestController
@RequestMapping("/api/departments")
@RequiredArgsConstructor
public class DepartmentController {

    private final DepartmentService departmentService;
    private final DepartmentMapper departmentMapper;

    // Yeni şöbə yaradır.
    @Operation(summary = "Yeni şöbə yarat", description = "Validasiya xətası olarsa 400 (ERR-1000), şöbə artıq mövcuddursa 409 (ERR-2201), ad istifadə olunursa 409 (ERR-2202) qaytarır")
    @PostMapping
    public ResponseEntity<DepartmentResponse> createDepartment(
            @Valid @RequestBody DepartmentRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(departmentService.createDepartment(request));
    }

    // ID üzrə şöbəni tapır.
    @Operation(summary = "Şöbəni ID ilə tap", description = "Tapılmasa 404 (ERR-2200) qaytarır")
    @GetMapping("/{id}")
    public ResponseEntity<DepartmentResponse> getDepartmentById(
            @PathVariable Long id) {

        return ResponseEntity.ok(departmentService.getDepartmentById(id));
    }

    // Şöbəni işçiləri ilə birlikdə qaytarır.
    @Operation(summary = "Şöbəni işçiləri ilə birlikdə gətir", description = "Tapılmasa 404 (ERR-2200) qaytarır")
    @GetMapping("/{id}/employees")
    public ResponseEntity<DepartmentResponse> getDepartmentWithEmployees(
            @PathVariable Long id) {

        Department department = departmentService.getDepartmentWithEmployees(id);

        return ResponseEntity.ok(departmentMapper.toResponse(department));
    }

    // Bütün şöbələri qaytarır.
    @Operation(summary = "Bütün şöbələri gətir", description = "Sistemdəki bütün şöbələrin siyahısını qaytarır")
    @GetMapping
    public ResponseEntity<List<DepartmentResponse>> getAllDepartments() {

        return ResponseEntity.ok(departmentService.getAllDepartments());
    }

    // İşçisi olmayan şöbələri qaytarır.
    @Operation(summary = "İşçisi olmayan şöbələri gətir", description = "Heç bir işçisi olmayan şöbələrin siyahısını qaytarır")
    @GetMapping("/without-employees")
    public ResponseEntity<List<DepartmentResponse>> getDepartmentsWithoutEmployees() {

        return ResponseEntity.ok(
                departmentService.getDepartmentsWithoutEmployees());
    }

    // Şöbə məlumatlarını yeniləyir.
    @Operation(summary = "Şöbə məlumatlarını yenilə", description = "Validasiya xətası olarsa 400 (ERR-1000), tapılmasa 404 (ERR-2200), ad istifadə olunursa 409 (ERR-2202) qaytarır")
    @PutMapping("/{id}")
    public ResponseEntity<DepartmentResponse> updateDepartment(
            @PathVariable Long id,
            @Valid @RequestBody DepartmentRequest request) {

        return ResponseEntity.ok(
                departmentService.updateDepartment(id, request));
    }

    // Şöbəni silir.
    @Operation(summary = "Şöbəni sil", description = "Tapılmasa 404 (ERR-2200), şöbədə işçi varsa 409 (ERR-2203) qaytarır")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDepartment(@PathVariable Long id) {

        departmentService.deleteDepartment(id);

        return ResponseEntity.noContent().build();
    }
}