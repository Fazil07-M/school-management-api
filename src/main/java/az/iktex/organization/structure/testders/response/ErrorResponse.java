package az.iktex.organization.structure.testders.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.Map;

@Schema(description = "Bütün xətalar üçün vahid cavab formatı")
public record ErrorResponse(
        @Schema(description = "HTTP status kodu", example = "404")
        int status,

        @Schema(description = "Unikal xəta kodu", example = "ERR-2000")
        String code,

        @Schema(description = "Seçilmiş dildə xəta mesajı", example = "Tələbə tapılmadı: 99999")
        String message,

        @Schema(description = "Sahə üzrə validasiya xətaları (yalnız validasiyada dolu olur)")
        Map<String, String> errors,

        @Schema(description = "Sorğunun unikal izləmə ID-si (X-Trace-Id ilə eyni)", example = "test-12345")
        String traceId,

        @Schema(description = "Xətanın baş verdiyi tarix və saat", example = "2026-11-03T09:58:08.290767")
        LocalDateTime timestamp
) {
}