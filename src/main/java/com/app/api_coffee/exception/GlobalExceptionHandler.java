package com.app.api_coffee.exception;

import com.app.api_coffee.dto.exceptionDTO.ErrorResponseDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    // ---------- Exceções de negócio ----------

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponseDTO> handleNotFound(ResourceNotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, "Not Found", ex.getMessage(), null);
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ErrorResponseDTO> handleConflict(ConflictException ex) {
        return build(HttpStatus.CONFLICT, "Conflict", ex.getMessage(), null);
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponseDTO> handleBusiness(BusinessException ex) {
        return build(HttpStatus.BAD_REQUEST, "Business Error", ex.getMessage(), null);
    }

    // ---------- Segurança ----------

    // Mensagem fixa: nunca revele se foi o e-mail ou a senha que falhou
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponseDTO> handleBadCredentials(BadCredentialsException ex) {
        return build(HttpStatus.UNAUTHORIZED, "Unauthorized", "Credenciais inválidas", null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponseDTO> handleAccessDenied(AccessDeniedException ex) {
        return build(HttpStatus.FORBIDDEN, "Forbidden", "Acesso negado", null);
    }

    // ---------- Qualquer erro inesperado: 500, sem vazar nada ----------

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDTO> handleUnexpected(Exception ex) {
        log.error("Erro inesperado", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error",
                "Ocorreu um erro inesperado", null);
    }

    // ---------- Validação (@Valid): vale para @RequestBody e @ModelAttribute ----------

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {

        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> errors.putIfAbsent(e.getField(), e.getDefaultMessage()));
        ex.getBindingResult().getGlobalErrors()
                .forEach(e -> errors.putIfAbsent(e.getObjectName(), e.getDefaultMessage()));

        return new ResponseEntity<>(
                buildBody(HttpStatus.BAD_REQUEST, "Validation Error", "Campos inválidos", errors),
                HttpStatus.BAD_REQUEST);
    }

    // ---------- Demais erros do Spring MVC (rota inexistente, 405, JSON inválido, upload grande...) ----------

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers,
            HttpStatusCode statusCode, WebRequest request) {

        HttpStatus status = HttpStatus.valueOf(statusCode.value());

        String message = (ex instanceof ResponseStatusException rse && rse.getReason() != null)
                ? rse.getReason()
                : defaultMessage(status);

        if (status.is5xxServerError()) {
            log.error("Erro do servidor", ex);
        }

        return new ResponseEntity<>(
                buildBody(status, status.getReasonPhrase(), message, null), headers, status);
    }

    // ---------- auxiliares ----------

    private String defaultMessage(HttpStatus status) {
        return switch (status) {
            case BAD_REQUEST -> "Requisição inválida";
            case NOT_FOUND -> "Recurso não encontrado";
            case METHOD_NOT_ALLOWED -> "Método não permitido para esta rota";
            case PAYLOAD_TOO_LARGE -> "Arquivo ou requisição grande demais";
            case UNSUPPORTED_MEDIA_TYPE -> "Tipo de conteúdo não suportado";
            default -> status.is5xxServerError()
                    ? "Ocorreu um erro inesperado"
                    : "Não foi possível processar a requisição";
        };
    }

    private ErrorResponseDTO buildBody(HttpStatus status, String error, String message,
                                       Map<String, String> details) {
        return ErrorResponseDTO.builder()
                .timestamp(LocalDateTime.now())
                .status(status.value())
                .error(error)
                .message(message)
                .details(details)
                .build();
    }

    private ResponseEntity<ErrorResponseDTO> build(HttpStatus status, String error, String message,
                                                   Map<String, String> details) {
        return ResponseEntity.status(status).body(buildBody(status, error, message, details));
    }
}