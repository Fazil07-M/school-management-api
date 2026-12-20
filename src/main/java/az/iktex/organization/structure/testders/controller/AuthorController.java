package az.iktex.organization.structure.testders.controller;

import az.iktex.organization.structure.testders.dto.request.AuthorRequest;
import az.iktex.organization.structure.testders.dto.response.AuthorResponse;
import az.iktex.organization.structure.testders.service.AuthorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Author", description = "Müəlliflərin idarə olunması")
@RestController
@RequestMapping("/api/authors")
@RequiredArgsConstructor
public class AuthorController {

    private final AuthorService authorService;

    // Yeni müəllif yaradır (yalnız ADMIN və ya MANAGER).
    @Operation(summary = "Yeni müəllif yarat", description = "Validasiya xətası olarsa 400 (ERR-1000), müəllif artıq mövcuddursa 409 (ERR-2401) qaytarır")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @PostMapping
    public ResponseEntity<AuthorResponse> createAuthor(
            @Valid @RequestBody AuthorRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(authorService.createAuthor(request));
    }

    // ID üzrə müəllifi tapır.
    @Operation(summary = "Müəllifi ID ilə tap", description = "Tapılmasa 404 (ERR-2400) qaytarır")
    @GetMapping("/{id}")
    public ResponseEntity<AuthorResponse> getAuthorById(
            @PathVariable Long id) {

        return ResponseEntity.ok(authorService.getAuthorById(id));
    }

    // Bütün müəllifləri qaytarır.
    @Operation(summary = "Bütün müəllifləri gətir", description = "Sistemdəki bütün müəlliflərin siyahısını qaytarır")
    @GetMapping
    public ResponseEntity<List<AuthorResponse>> getAllAuthors() {

        return ResponseEntity.ok(authorService.getAllAuthors());
    }

    // Ölkəyə görə müəllifləri tapır.
    @Operation(summary = "Ölkəyə görə müəllifləri tap", description = "Verilən ölkəyə aid müəlliflərin siyahısını qaytarır")
    @GetMapping("/country/{country}")
    public ResponseEntity<List<AuthorResponse>> getAuthorsByCountry(
            @PathVariable String country) {

        return ResponseEntity.ok(
                authorService.getAuthorsByCountry(country));
    }

    // Kitabı olmayan müəllifləri qaytarır.
    @Operation(summary = "Kitabı olmayan müəllifləri gətir", description = "Heç bir kitaba bağlanmamış müəlliflərin siyahısını qaytarır")
    @GetMapping("/without-books")
    public ResponseEntity<List<AuthorResponse>> getAuthorsWithoutBooks() {

        return ResponseEntity.ok(
                authorService.getAuthorsWithoutBooks());
    }

    // Müəllif məlumatlarını yeniləyir (yalnız ADMIN və ya MANAGER).
    @Operation(summary = "Müəllif məlumatlarını yenilə", description = "Validasiya xətası olarsa 400 (ERR-1000), tapılmasa 404 (ERR-2400), artıq mövcuddursa 409 (ERR-2401) qaytarır")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @PutMapping("/{id}")
    public ResponseEntity<AuthorResponse> updateAuthor(
            @PathVariable Long id,
            @Valid @RequestBody AuthorRequest request) {

        return ResponseEntity.ok(
                authorService.updateAuthor(id, request));
    }

    // Müəllifi silir (yalnız ADMIN).
    @Operation(summary = "Müəllifi sil", description = "Tapılmasa 404 (ERR-2400) qaytarır")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAuthor(@PathVariable Long id) {

        authorService.deleteAuthor(id);

        return ResponseEntity.noContent().build();
    }
}