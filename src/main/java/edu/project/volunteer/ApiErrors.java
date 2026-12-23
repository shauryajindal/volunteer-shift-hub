package edu.project.volunteer;

import java.util.Map;
import java.util.TreeMap;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
class ApiErrors {
    record Error(String code, String message, Map<String, String> fields) {}

    @ExceptionHandler(Problem.class)
    ResponseEntity<Error> problem(Problem ex) {
        return ResponseEntity.status(ex.status)
                .body(new Error(ex.code, ex.getMessage(), Map.of()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Error> invalidFields(MethodArgumentNotValidException ex) {
        Map<String, String> fields = new TreeMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> fields.putIfAbsent(error.getField(), error.getDefaultMessage()));
        return ResponseEntity.badRequest().body(new Error("invalid_request", "Check the input fields.", fields));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Error> invalidBody() {
        return ResponseEntity.badRequest()
                .body(new Error("invalid_request", "Send a valid JSON body with the expected field types.", Map.of()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<Error> invalidParameter(MethodArgumentTypeMismatchException ex) {
        return ResponseEntity.badRequest().body(new Error("invalid_request", "Check the URL parameters.",
                Map.of(ex.getName(), "Invalid value.")));
    }

    static class Problem extends RuntimeException {
        final HttpStatus status;
        final String code;

        Problem(HttpStatus status, String code, String message) {
            super(message);
            this.status = status;
            this.code = code;
        }

        static Problem missing(String resource) {
            return new Problem(HttpStatus.NOT_FOUND, "not_found", resource + " was not found.");
        }

        static Problem conflict(String code, String message) {
            return new Problem(HttpStatus.CONFLICT, code, message);
        }

        static Problem invalid(String message) {
            return new Problem(HttpStatus.BAD_REQUEST, "invalid_request", message);
        }
    }
}
