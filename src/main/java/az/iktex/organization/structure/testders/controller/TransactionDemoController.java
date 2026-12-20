package az.iktex.organization.structure.testders.controller;

import az.iktex.organization.structure.testders.service.EnrollmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Transaction Demo", description = "Tranzaksiya propagation davranışının test olunması")
@RestController
@RequestMapping("/api/tx-demo")
@RequiredArgsConstructor
public class TransactionDemoController {

    private final EnrollmentService enrollmentService;

    // Tranzaksiya olmadan MANDATORY metodunu çağırır.
    @Operation(summary = "Kursa yer ayır (MANDATORY test)", description = "Aktiv tranzaksiya olmadan MANDATORY propagation metodunu çağırır. Tranzaksiya olmadıqda xəta (IllegalTransactionStateException) qaytarır")
    @PostMapping("/reserve-seat/{courseId}")
    public ResponseEntity<String> reserveSeat(
            @PathVariable Long courseId) {

        enrollmentService.reserveSeat(courseId);

        return ResponseEntity.ok("Seat reserved successfully");
    }
}