package com.aiagents.poc.config;

import com.aiagents.poc.model.AgentResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<AgentResponse> handleValidation(MethodArgumentNotValidException ex) {
        List<String> errors = ex.getBindingResult().getFieldErrors()
                .stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.toList());
        return ResponseEntity.badRequest().body(
                AgentResponse.builder()
                        .success(false)
                        .error("Validation failed: " + String.join("; ", errors))
                        .completedAt(Instant.now())
                        .build());
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<AgentResponse> handleRuntime(RuntimeException ex) {
        String message = ex.getMessage();
        HttpStatus status = message != null && message.contains("401")
                ? HttpStatus.UNAUTHORIZED : HttpStatus.INTERNAL_SERVER_ERROR;

        return ResponseEntity.status(status).body(
                AgentResponse.builder()
                        .success(false)
                        .error(message)
                        .completedAt(Instant.now())
                        .build());
    }
}
