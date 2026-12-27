package com.gabby.notification_system.exception;

import com.gabby.notification_system.dto.ErrorResponseDto;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.ArrayList;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(InvalidNotificationRequestException.class)
    public ResponseEntity<ErrorResponseDto> handleInvalidRequest(InvalidNotificationRequestException exception) {

        return ResponseEntity.badRequest().body(
                new ErrorResponseDto("INVALID_NOTIFICATION_REQUEST", exception.getMessage()));
    }
    @ExceptionHandler(IdempotencyConflictException.class)
    public ResponseEntity<ErrorResponseDto> handleIdempotencyConflict(IdempotencyConflictException exception) {

        return ResponseEntity.status(HttpStatus.CONFLICT).body(
                new ErrorResponseDto("IDEMPOTENCY_CONFLICT", exception.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDto> handleValidationErrors(MethodArgumentNotValidException exception) {

        List<String> errors = new ArrayList<>();

        for (FieldError error : exception.getBindingResult().getFieldErrors()) {
            errors.add(error.getField() + ": " + error.getDefaultMessage());
        }

        return ResponseEntity.badRequest().body(new ErrorResponseDto("VALIDATION_ERROR", String.join("; ", errors)));
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ErrorResponseDto> handleMissingHeader(MissingRequestHeaderException exception) {

        return ResponseEntity.badRequest().body(
                new ErrorResponseDto("MISSING_REQUIRED_HEADER", "Missing required header: " + exception.getHeaderName()
                )
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponseDto> handleInvalidRequestBody(
            HttpMessageNotReadableException exception
    ) {

        return ResponseEntity.badRequest().body(
                new ErrorResponseDto("INVALID_REQUEST_BODY", "Request body is malformed or contains unsupported values"
                )
        );
    }
}