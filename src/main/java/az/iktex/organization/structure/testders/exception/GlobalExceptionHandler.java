package az.iktex.organization.structure.testders.exception;

import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.response.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.context.MessageSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final MessageSource messageSource;
    private final LocaleResolver localeResolver;

    @ExceptionHandler(BaseException.class)
    public ResponseEntity<ErrorResponse> handleBaseException(BaseException ex, HttpServletRequest request) {
        return build(request, ex, ex.getErrorCode(), Collections.emptyMap(), ex.getArgs());
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleBadCredentials(BadCredentialsException ex, HttpServletRequest request) {
        return build(request, ex, ErrorCode.AUTH_BAD_CREDENTIALS, Collections.emptyMap());
    }

    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ErrorResponse> handleDisabled(DisabledException ex, HttpServletRequest request) {
        return build(request, ex, ErrorCode.AUTH_ACCOUNT_DISABLED, Collections.emptyMap());
    }

    // AuthorizationDeniedException (@PreAuthorize) de bura dusur
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return build(request, ex, ErrorCode.AUTH_ACCESS_DENIED, Collections.emptyMap());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            errors.put(fieldError.getField(), fieldError.getDefaultMessage());
        }
        return build(request, ex, ErrorCode.VALIDATION_ERROR, errors);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleMalformed(HttpMessageNotReadableException ex, HttpServletRequest request) {
        return build(request, ex, ErrorCode.MALFORMED_REQUEST, Collections.emptyMap());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        return build(request, ex, ErrorCode.TYPE_MISMATCH, Collections.emptyMap(), ex.getName());
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParam(MissingServletRequestParameterException ex, HttpServletRequest request) {
        return build(request, ex, ErrorCode.MISSING_PARAMETER, Collections.emptyMap(), ex.getParameterName());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
        return build(request, ex, ErrorCode.METHOD_NOT_SUPPORTED, Collections.emptyMap(), ex.getMethod());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResource(NoResourceFoundException ex, HttpServletRequest request) {
        return build(request, ex, ErrorCode.URL_NOT_FOUND, Collections.emptyMap(), request.getRequestURI());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        return build(request, ex, ErrorCode.DATA_INTEGRITY_VIOLATION, Collections.emptyMap());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleAll(Exception ex, HttpServletRequest request) {
        // Daxili detallar yalnız loqa yazılır, cavaba qaytarılmır
        return build(request, ex, ErrorCode.INTERNAL_ERROR, Collections.emptyMap());
    }

    private ResponseEntity<ErrorResponse> build(HttpServletRequest request,
                                                Exception ex,
                                                ErrorCode errorCode,
                                                Map<String, String> errors,
                                                Object... args) {
        HttpStatus status = errorCode.getStatus();
        Map<String, String> safeErrors = errors == null ? Collections.emptyMap() : errors;
        logError(request, ex, errorCode, safeErrors, args);

        Locale locale = localeResolver.resolveLocale(request);
        String key = errorCode.getMessageKey();
        String message = messageSource.getMessage(key, args, key, locale);

        ErrorResponse body = new ErrorResponse(
                status.value(),
                errorCode.getCode(),
                message,
                safeErrors,
                MDC.get("traceId"),
                LocalDateTime.now()
        );
        return ResponseEntity.status(status).body(body);
    }

    private void logError(HttpServletRequest request,
                          Exception ex,
                          ErrorCode errorCode,
                          Map<String, String> errors,
                          Object... args) {
        HttpStatus status = errorCode.getStatus();
        String method = request.getMethod();
        String uri = request.getRequestURI();
        String exName = ex.getClass().getSimpleName();

        if (status.is5xxServerError()) {
            log.error("Request failed: {} {} -> {} {} ({}) [{}] args={} errors={}",
                    method, uri, status.value(), errorCode.getCode(), errorCode.getMessageKey(),
                    exName, Arrays.toString(args), errors, ex);
        } else {
            log.warn("Request failed: {} {} -> {} {} ({}) [{}] args={} errors={}",
                    method, uri, status.value(), errorCode.getCode(), errorCode.getMessageKey(),
                    exName, Arrays.toString(args), errors);
        }
    }
}