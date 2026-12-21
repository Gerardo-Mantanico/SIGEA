package SIGEC.gt.api;

import SIGEC.gt.core.application.BusinessException;
import SIGEC.gt.core.application.NotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.net.URI;
import java.time.Instant;
import java.util.List;

/**
 * Todas las respuestas de error usan Problem Details (RFC 9457, {@code application/problem+json})
 * con las extensiones {@code code}, {@code timestamp} y {@code fieldErrors}.
 * Incluye 401 y 403, que llegan aquí desde la cadena de seguridad.
 */
@RestControllerAdvice
public class ApiExceptionHandler {
    public record FieldError(String field, String message) { }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ProblemDetail> invalid(MethodArgumentNotValidException exception, HttpServletRequest request) {
        List<FieldError> fields = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldError(error.getField(), error.getDefaultMessage())).toList();
        return problem(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "La solicitud contiene datos inválidos", request, fields);
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, HttpMessageNotReadableException.class,
            MissingServletRequestParameterException.class})
    ResponseEntity<ProblemDetail> malformed(Exception exception, HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST", "La solicitud no tiene un formato válido", request);
    }

    @ExceptionHandler(NotFoundException.class)
    ResponseEntity<ProblemDetail> notFound(NotFoundException exception, HttpServletRequest request) {
        return problem(HttpStatus.NOT_FOUND, exception.code(), exception.getMessage(), request);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ProblemDetail> noResource(NoResourceFoundException exception, HttpServletRequest request) {
        return problem(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "El recurso solicitado no existe", request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ProblemDetail> methodNotAllowed(HttpRequestMethodNotSupportedException exception,
                                                   HttpServletRequest request) {
        return problem(HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED", "Método HTTP no permitido", request);
    }

    @ExceptionHandler(BusinessException.class)
    ResponseEntity<ProblemDetail> business(BusinessException exception, HttpServletRequest request) {
        HttpStatus status = exception.code().startsWith("INVALID_") ? HttpStatus.BAD_REQUEST : HttpStatus.CONFLICT;
        return problem(status, exception.code(), exception.getMessage(), request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ProblemDetail> constraint(DataIntegrityViolationException exception, HttpServletRequest request) {
        String details = exception.getMostSpecificCause().getMessage();
        String code = "CONSTRAINT_VIOLATION";
        String message = "La operación viola una restricción de datos";
        if (details != null && details.contains("uq_students_carnet")) {
            code = "DUPLICATE_CARNET";
            message = "El carné ya está registrado";
        } else if (details != null && details.contains("uq_courses_codigo")) {
            code = "DUPLICATE_COURSE_CODE";
            message = "El código del curso ya está registrado";
        } else if (details != null && details.contains("uq_assignments_student_course")) {
            code = "COURSE_ALREADY_ASSIGNED";
            message = "El estudiante ya está inscrito en el curso";
        }
        return problem(HttpStatus.CONFLICT, code, message, request);
    }

    // ---- Seguridad: 401 ----

    @ExceptionHandler({BadCredentialsException.class, AccountStatusException.class})
    ResponseEntity<ProblemDetail> badCredentials(AuthenticationException exception, HttpServletRequest request) {
        return unauthorized("INVALID_CREDENTIALS", "Usuario o contraseña incorrectos",
                "Bearer", request);
    }

    @ExceptionHandler(InvalidBearerTokenException.class)
    ResponseEntity<ProblemDetail> invalidToken(InvalidBearerTokenException exception, HttpServletRequest request) {
        return unauthorized("INVALID_TOKEN", "El token no es válido, expiró o no fue emitido por esta API",
                "Bearer error=\"invalid_token\"", request);
    }

    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<ProblemDetail> unauthenticated(AuthenticationException exception, HttpServletRequest request) {
        return unauthorized("UNAUTHORIZED", "Se requiere un token Bearer válido para acceder a este recurso",
                "Bearer", request);
    }

    // ---- Seguridad: 403 ----

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ProblemDetail> forbidden(AccessDeniedException exception, HttpServletRequest request) {
        return problem(HttpStatus.FORBIDDEN, "ACCESS_DENIED",
                "No tiene el permiso requerido para realizar esta operación", request);
    }

    private ResponseEntity<ProblemDetail> unauthorized(String code, String message, String challenge,
                                                       HttpServletRequest request) {
        ResponseEntity<ProblemDetail> response = problem(HttpStatus.UNAUTHORIZED, code, message, request);
        return ResponseEntity.status(response.getStatusCode())
                .headers(response.getHeaders())
                .header(HttpHeaders.WWW_AUTHENTICATE, challenge)
                .body(response.getBody());
    }

    private ResponseEntity<ProblemDetail> problem(HttpStatus status, String code, String message,
                                                  HttpServletRequest request) {
        return problem(status, code, message, request, List.of());
    }

    private ResponseEntity<ProblemDetail> problem(HttpStatus status, String code, String message,
                                                  HttpServletRequest request, List<FieldError> fields) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, message);
        problem.setTitle(status.getReasonPhrase());
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("code", code);
        problem.setProperty("timestamp", Instant.now().toString());
        problem.setProperty("fieldErrors", fields);
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(problem);
    }
}
