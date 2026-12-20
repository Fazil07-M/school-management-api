package az.iktex.organization.structure.testders.controller;

import az.iktex.organization.structure.testders.dto.request.PassportRequest;
import az.iktex.organization.structure.testders.dto.request.UserRequest;
import az.iktex.organization.structure.testders.dto.response.PassportResponse;
import az.iktex.organization.structure.testders.dto.response.UserResponse;
import az.iktex.organization.structure.testders.entity.Gender;
import az.iktex.organization.structure.testders.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "User", description = "İstifadəçilərin və pasport məlumatlarının idarə olunması")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    // Yeni istifadəçi yaradır.
    @Operation(summary = "Yeni istifadəçi yarat", description = "Validasiya xətası olarsa 400 (ERR-1000), email artıq istifadə olunursa 409 (ERR-2601) qaytarır")
    @PostMapping
    public ResponseEntity<UserResponse> createUser(
            @Valid @RequestBody UserRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(userService.createUser(request));
    }

    // ID üzrə istifadəçini tapır.
    @Operation(summary = "İstifadəçini ID ilə tap", description = "Tapılmasa 404 (ERR-2600) qaytarır")
    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getUserById(
            @PathVariable Long id) {

        return ResponseEntity.ok(userService.getUserById(id));
    }

    // Email üzrə istifadəçini tapır.
    @Operation(summary = "İstifadəçini email ilə tap", description = "Tapılmasa 404 (ERR-2600) qaytarır")
    @GetMapping("/email/{email}")
    public ResponseEntity<UserResponse> getUserByEmail(
            @PathVariable String email) {

        return ResponseEntity.ok(userService.getUserByEmail(email));
    }

    // Bütün istifadəçiləri qaytarır.
    @Operation(summary = "Bütün istifadəçiləri gətir", description = "Sistemdəki bütün istifadəçilərin siyahısını qaytarır")
    @GetMapping
    public ResponseEntity<List<UserResponse>> getAllUsers() {

        return ResponseEntity.ok(userService.getAllUsers());
    }

    // Gender üzrə istifadəçiləri filtrləyir.
    @Operation(summary = "Cinsə görə istifadəçiləri gətir", description = "Verilən cinsə (gender) uyğun istifadəçilərin siyahısını qaytarır")
    @GetMapping("/gender/{gender}")
    public ResponseEntity<List<UserResponse>> getUsersByGender(
            @PathVariable Gender gender) {

        return ResponseEntity.ok(userService.getUsersByGender(gender));
    }

    // Pasportu olmayan istifadəçiləri qaytarır.
    @Operation(summary = "Pasportu olmayan istifadəçiləri gətir", description = "Pasport məlumatı əlavə edilməmiş istifadəçilərin siyahısını qaytarır")
    @GetMapping("/without-passport")
    public ResponseEntity<List<UserResponse>> getUsersWithoutPassport() {

        return ResponseEntity.ok(userService.getUsersWithoutPassport());
    }

    // İstifadəçi məlumatlarını yeniləyir.
    @Operation(summary = "İstifadəçi məlumatlarını yenilə", description = "Validasiya xətası olarsa 400 (ERR-1000), tapılmasa 404 (ERR-2600), email artıq istifadə olunursa 409 (ERR-2601) qaytarır")
    @PutMapping("/{id}")
    public ResponseEntity<UserResponse> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UserRequest request) {

        return ResponseEntity.ok(userService.updateUser(id, request));
    }

    // İstifadəçini silir.
    @Operation(summary = "İstifadəçini sil", description = "Tapılmasa 404 (ERR-2600) qaytarır")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {

        userService.deleteUser(id);

        return ResponseEntity.noContent().build();
    }

    // İstifadəçiyə pasport əlavə edir.
    @Operation(summary = "İstifadəçiyə pasport əlavə et", description = "Validasiya xətası olarsa 400 (ERR-1000), istifadəçi tapılmasa 404 (ERR-2600), pasport artıq mövcuddursa 409 (ERR-2603) qaytarır")
    @PostMapping("/{userId}/passport")
    public ResponseEntity<PassportResponse> addPassport(
            @PathVariable Long userId,
            @Valid @RequestBody PassportRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(userService.addPassport(userId, request));
    }

    // İstifadəçinin pasportunu qaytarır.
    @Operation(summary = "İstifadəçinin pasportunu gətir", description = "İstifadəçi tapılmasa 404 (ERR-2600), pasport tapılmasa 404 (ERR-2602) qaytarır")
    @GetMapping("/{userId}/passport")
    public ResponseEntity<PassportResponse> getPassport(
            @PathVariable Long userId) {

        return ResponseEntity.ok(userService.getPassport(userId));
    }

    // İstifadəçinin pasportunu silir.
    @Operation(summary = "İstifadəçinin pasportunu sil", description = "İstifadəçi tapılmasa 404 (ERR-2600), pasport tapılmasa 404 (ERR-2602) qaytarır")
    @DeleteMapping("/{userId}/passport")
    public ResponseEntity<Void> deletePassport(
            @PathVariable Long userId) {

        userService.deletePassport(userId);

        return ResponseEntity.noContent().build();
    }
}