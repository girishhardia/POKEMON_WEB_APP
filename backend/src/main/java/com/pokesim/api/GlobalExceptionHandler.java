package com.pokesim.api;

import com.pokesim.api.dto.ApiErrorDTO;
import com.pokesim.battle.ConflictActionException;
import com.pokesim.battle.ForbiddenActionException;
import com.pokesim.battle.ResourceNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiErrorDTO handleNotFound(ResourceNotFoundException ex) {
        return new ApiErrorDTO("NOT_FOUND", ex.getMessage());
    }

    @ExceptionHandler(ForbiddenActionException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ApiErrorDTO handleForbidden(ForbiddenActionException ex) {
        return new ApiErrorDTO("FORBIDDEN", ex.getMessage());
    }

    @ExceptionHandler({ConflictActionException.class, IllegalStateException.class})
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiErrorDTO handleConflict(RuntimeException ex) {
        return new ApiErrorDTO("CONFLICT", ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiErrorDTO handleBadRequest(IllegalArgumentException ex) {
        return new ApiErrorDTO("BAD_REQUEST", ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiErrorDTO handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .orElse("Validation failed");
        return new ApiErrorDTO("VALIDATION_ERROR", message);
    }
}
