package az.iktex.organization.structure.testders.controller;

import az.iktex.organization.structure.testders.dto.request.BookRequest;
import az.iktex.organization.structure.testders.dto.response.BookResponse;
import az.iktex.organization.structure.testders.service.BookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Book", description = "Kitabların və müəllif əlaqələrinin idarə olunması")
@RestController
@RequestMapping("/api/books")
@RequiredArgsConstructor
public class BookController {

    private final BookService bookService;

    // Yeni kitab yaradır.
    @Operation(summary = "Yeni kitab yarat", description = "Validasiya xətası olarsa 400 (ERR-1000), kitab artıq mövcuddursa 409 (ERR-2501) qaytarır")
    @PostMapping
    public ResponseEntity<BookResponse> createBook(
            @Valid @RequestBody BookRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(bookService.createBook(request));
    }

    // ID üzrə kitabı müəllifləri ilə birlikdə tapır.
    @Operation(summary = "Kitabı ID ilə tap", description = "Tapılmasa 404 (ERR-2500) qaytarır")
    @GetMapping("/{id}")
    public ResponseEntity<BookResponse> getBookById(
            @PathVariable Long id) {

        return ResponseEntity.ok(bookService.getBookById(id));
    }

    // Bütün kitabları qaytarır.
    @Operation(summary = "Bütün kitabları gətir", description = "Sistemdəki bütün kitabların siyahısını qaytarır")
    @GetMapping
    public ResponseEntity<List<BookResponse>> getAllBooks() {

        return ResponseEntity.ok(bookService.getAllBooks());
    }

    // Başlığa görə kitabları axtarır.
    @Operation(summary = "Başlığa görə kitab axtar", description = "Parametr göndərilməzsə 400 (ERR-1004) qaytarır")
    @GetMapping("/search")
    public ResponseEntity<List<BookResponse>> searchBooksByTitle(
            @RequestParam String title) {

        return ResponseEntity.ok(
                bookService.searchBooksByTitle(title));
    }

    // Müəllifi kitaba əlavə edir.
    @Operation(summary = "Müəllifi kitaba bağla", description = "Kitab tapılmasa 404 (ERR-2500), müəllif tapılmasa 404 (ERR-2400), artıq bağlıdırsa 409 (ERR-2502) qaytarır")
    @PostMapping("/{bookId}/authors/{authorId}")
    public ResponseEntity<BookResponse> addAuthorToBook(
            @PathVariable Long bookId,
            @PathVariable Long authorId) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(bookService.addAuthorToBook(bookId, authorId));
    }

    // Müəllifi kitabdan çıxarır.
    @Operation(summary = "Müəllifi kitabdan çıxar", description = "Kitab tapılmasa 404 (ERR-2500), müəllif tapılmasa 404 (ERR-2400), əlaqə yoxdursa 404 (ERR-2503) qaytarır")
    @DeleteMapping("/{bookId}/authors/{authorId}")
    public ResponseEntity<Void> removeAuthorFromBook(
            @PathVariable Long bookId,
            @PathVariable Long authorId) {

        bookService.removeAuthorFromBook(bookId, authorId);

        return ResponseEntity.noContent().build();
    }

    // Kitab məlumatlarını yeniləyir.
    @Operation(summary = "Kitab məlumatlarını yenilə", description = "Validasiya xətası olarsa 400 (ERR-1000), tapılmasa 404 (ERR-2500), artıq mövcuddursa 409 (ERR-2501) qaytarır")
    @PutMapping("/{id}")
    public ResponseEntity<BookResponse> updateBook(
            @PathVariable Long id,
            @Valid @RequestBody BookRequest request) {

        return ResponseEntity.ok(
                bookService.updateBook(id, request));
    }

    // Kitabı silir.
    @Operation(summary = "Kitabı sil", description = "Tapılmasa 404 (ERR-2500) qaytarır")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBook(@PathVariable Long id) {

        bookService.deleteBook(id);

        return ResponseEntity.noContent().build();
    }
}