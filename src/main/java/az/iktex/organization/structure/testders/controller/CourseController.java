package az.iktex.organization.structure.testders.controller;

import az.iktex.organization.structure.testders.dto.request.CourseRequest;
import az.iktex.organization.structure.testders.dto.response.CourseResponse;
import az.iktex.organization.structure.testders.dto.response.StudentResponse;
import az.iktex.organization.structure.testders.service.CourseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Course", description = "Kursların idarə olunması")
@RestController
@RequestMapping("/api/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    // Yeni kurs yaradır (yalnız ADMIN və ya MANAGER).
    @Operation(summary = "Yeni kurs yarat", description = "Validasiya xətası olarsa 400 (ERR-1000), kurs artıq mövcuddursa 409 (ERR-2101), ad istifadə olunursa 409 (ERR-2102) qaytarır")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @PostMapping
    public ResponseEntity<CourseResponse> createCourse(
            @Valid @RequestBody CourseRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(courseService.createCourse(request));
    }

    // ID üzrə kursu tapır.
    @Operation(summary = "Kursu ID ilə tap", description = "Tapılmasa 404 (ERR-2100) qaytarır")
    @GetMapping("/{id}")
    public ResponseEntity<CourseResponse> getCourseById(
            @PathVariable Long id) {

        return ResponseEntity.ok(courseService.getCourseById(id));
    }

    // Bütün kursları qaytarır.
    @Operation(summary = "Bütün kursları gətir", description = "Sistemdəki bütün kursların siyahısını qaytarır")
    @GetMapping
    public ResponseEntity<List<CourseResponse>> getAllCourses() {

        return ResponseEntity.ok(courseService.getAllCourses());
    }

    // Kursa yazılmış tələbələri qaytarır.
    @Operation(summary = "Kursun tələbələrini gətir", description = "Kurs tapılmasa 404 (ERR-2100) qaytarır")
    @GetMapping("/{id}/students")
    public ResponseEntity<List<StudentResponse>> getStudentsByCourse(
            @PathVariable Long id) {

        return ResponseEntity.ok(courseService.getStudentsByCourse(id));
    }

    // Kursa yazılmış tələbələrin sayını qaytarır.
    @Operation(summary = "Kursdakı tələbə sayını gətir", description = "Kurs tapılmasa 404 (ERR-2100) qaytarır")
    @GetMapping("/{id}/students/count")
    public ResponseEntity<Integer> countStudentsByCourse(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                courseService.countStudentsByCourse(id));
    }

    // Kurs məlumatlarını yeniləyir (yalnız ADMIN və ya MANAGER).
    @Operation(summary = "Kurs məlumatlarını yenilə", description = "Validasiya xətası olarsa 400 (ERR-1000), tapılmasa 404 (ERR-2100), ad istifadə olunursa 409 (ERR-2102) qaytarır")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @PutMapping("/{id}")
    public ResponseEntity<CourseResponse> updateCourse(
            @PathVariable Long id,
            @Valid @RequestBody CourseRequest request) {

        return ResponseEntity.ok(
                courseService.updateCourse(id, request));
    }

    // Kursu silir (yalnız ADMIN).
    @Operation(summary = "Kursu sil", description = "Tapılmasa 404 (ERR-2100) qaytarır")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCourse(@PathVariable Long id) {

        courseService.deleteCourse(id);

        return ResponseEntity.noContent().build();
    }
}