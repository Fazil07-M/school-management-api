package az.iktex.organization.structure.testders.controller;

import az.iktex.organization.structure.testders.dto.request.StudentRequest;
import az.iktex.organization.structure.testders.dto.response.StudentResponse;
import az.iktex.organization.structure.testders.service.StudentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Student", description = "Tələbələrin və kurs qeydiyyatlarının idarə olunması")
@RestController
@RequestMapping("/api/students")
@RequiredArgsConstructor
public class StudentController {

    private final StudentService studentService;

    // Yeni tələbə yaradır.
    @Operation(summary = "Yeni tələbə yarat", description = "Validasiya xətası olarsa 400 (ERR-1000), tələbə artıq mövcuddursa 409 (ERR-2001) qaytarır")
    @PostMapping
    public ResponseEntity<StudentResponse> createStudent(
            @Valid @RequestBody StudentRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(studentService.createStudent(request));
    }

    // ID üzrə tələbəni kursları ilə birlikdə tapır.
    @Operation(summary = "Tələbəni ID ilə tap", description = "Tapılmasa 404 (ERR-2000) qaytarır")
    @GetMapping("/{id}")
    public ResponseEntity<StudentResponse> getStudentById(
            @PathVariable Long id) {

        return ResponseEntity.ok(studentService.getStudentById(id));
    }

    // Bütün tələbələri qaytarır.
    @Operation(summary = "Bütün tələbələri gətir", description = "Sistemdəki bütün tələbələrin siyahısını qaytarır")
    @GetMapping
    public ResponseEntity<List<StudentResponse>> getAllStudents() {

        return ResponseEntity.ok(studentService.getAllStudents());
    }

    // Ad üzrə tələbələri tapır.
    @Operation(summary = "Ada görə tələbə axtar", description = "Parametr göndərilməzsə 400 (ERR-1004) qaytarır")
    @GetMapping("/search")
    public ResponseEntity<List<StudentResponse>> getStudentsByName(
            @RequestParam String name) {

        return ResponseEntity.ok(studentService.getStudentsByName(name));
    }

    // Heç bir kursu olmayan tələbələri qaytarır.
    @Operation(summary = "Kursu olmayan tələbələri gətir", description = "Heç bir kursa yazılmamış tələbələrin siyahısını qaytarır")
    @GetMapping("/without-courses")
    public ResponseEntity<List<StudentResponse>> getStudentsWithoutCourses() {

        return ResponseEntity.ok(
                studentService.getStudentsWithoutCourses());
    }

    // Tələbəni kursa yazır.
    @Operation(summary = "Tələbəni kursa yaz", description = "Tələbə tapılmasa 404 (ERR-2000), kurs tapılmasa 404 (ERR-2100), artıq yazılıbsa 409 (ERR-2002) qaytarır")
    @PostMapping("/{studentId}/courses/{courseId}")
    public ResponseEntity<StudentResponse> enrollStudent(
            @PathVariable Long studentId,
            @PathVariable Long courseId) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(studentService.enrollStudent(studentId, courseId));
    }

    // Tələbəni kursdan çıxarır.
    @Operation(summary = "Tələbəni kursdan çıxar", description = "Tələbə tapılmasa 404 (ERR-2000), kurs tapılmasa 404 (ERR-2100), qeydiyyat yoxdursa 404 (ERR-2003) qaytarır")
    @DeleteMapping("/{studentId}/courses/{courseId}")
    public ResponseEntity<StudentResponse> unenrollStudent(
            @PathVariable Long studentId,
            @PathVariable Long courseId) {

        return ResponseEntity.ok(
                studentService.unenrollStudent(studentId, courseId));
    }

    // Tələbə məlumatlarını yeniləyir.
    @Operation(summary = "Tələbə məlumatlarını yenilə", description = "Validasiya xətası olarsa 400 (ERR-1000), tapılmasa 404 (ERR-2000), artıq mövcuddursa 409 (ERR-2001) qaytarır")
    @PutMapping("/{id}")
    public ResponseEntity<StudentResponse> updateStudent(
            @PathVariable Long id,
            @Valid @RequestBody StudentRequest request) {

        return ResponseEntity.ok(
                studentService.updateStudent(id, request));
    }

    // Tələbənin kurs sayını qaytarır.
    @Operation(summary = "Tələbənin kurs sayını gətir", description = "Tələbə tapılmasa 404 (ERR-2000) qaytarır")
    @GetMapping("/{id}/courses/count")
    public ResponseEntity<Integer> countStudentCourses(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                studentService.countStudentCourses(id));
    }

    // Tələbəni silir.
    @Operation(summary = "Tələbəni sil", description = "Tapılmasa 404 (ERR-2000) qaytarır")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteStudent(@PathVariable Long id) {

        studentService.deleteStudent(id);

        return ResponseEntity.noContent().build();
    }
}