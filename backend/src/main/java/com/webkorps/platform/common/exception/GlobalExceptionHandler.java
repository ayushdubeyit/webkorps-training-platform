package com.webkorps.platform.common.exception;


import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.MethodArgumentNotValidException;
import com.webkorps.platform.tracker.service.InvalidTrackerOperationException;
import com.webkorps.platform.tracker.service.TrainingTrackerService.DuplicateDailyLogException;
import com.webkorps.platform.tracker.service.TrainingTrackerService.DuplicateEnrollmentException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleRequestValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getDefaultMessage())
                .findFirst().orElse("Request validation failed");
        ApiError error = new ApiError(HttpStatus.BAD_REQUEST.value(), "Bad Request", message);
        return ResponseEntity.badRequest().body(error);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiError> handleResourceNotFound(
            ResourceNotFoundException ex) {

        ApiError error = new ApiError(
                HttpStatus.NOT_FOUND.value(),
                "Not Found",
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }
    @ExceptionHandler(EmailAlreadyExistsException.class)
    public ResponseEntity<ApiError> handleEmailAlreadyExists(
            EmailAlreadyExistsException ex) {

        ApiError error = new ApiError(
                HttpStatus.CONFLICT.value(),
                "Conflict",
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    @ExceptionHandler(DomainNameAlreadyExistsException.class)
    public ResponseEntity<ApiError> handleDomainNameAlreadyExists(
            DomainNameAlreadyExistsException ex) {
        ApiError error = new ApiError(HttpStatus.CONFLICT.value(), "Conflict", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    @ExceptionHandler(DuplicateTrainingModuleFileException.class)
    public ResponseEntity<ApiError> handleDuplicateTrainingModuleFile(
            DuplicateTrainingModuleFileException ex) {
        ApiError error = new ApiError(HttpStatus.CONFLICT.value(), "Duplicate File", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    @ExceptionHandler(InvalidTrainingDomainException.class)
    public ResponseEntity<ApiError> handleInvalidTrainingDomain(
            InvalidTrainingDomainException ex) {
        ApiError error = new ApiError(HttpStatus.BAD_REQUEST.value(), "Bad Request", ex.getMessage());
        return ResponseEntity.badRequest().body(error);
    }

    @ExceptionHandler(InvalidAccountStatusException.class)
    public ResponseEntity<ApiError> handleInvalidAccountStatus(InvalidAccountStatusException ex) {
        ApiError error = new ApiError(HttpStatus.FORBIDDEN.value(), "Forbidden", ex.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
    }

    @ExceptionHandler({InvalidTrainingFileException.class, IllegalArgumentException.class})
    public ResponseEntity<ApiError> handleInvalidUpload(RuntimeException ex) {
        ApiError error = new ApiError(HttpStatus.BAD_REQUEST.value(), "Bad Request", ex.getMessage());
        return ResponseEntity.badRequest().body(error);
    }

    @ExceptionHandler(InvalidTrackerOperationException.class)
    public ResponseEntity<ApiError> handleInvalidTrackerOperation(InvalidTrackerOperationException ex) {
        ApiError error = new ApiError(HttpStatus.BAD_REQUEST.value(), "Bad Request", ex.getMessage());
        return ResponseEntity.badRequest().body(error);
    }

    @ExceptionHandler({DuplicateEnrollmentException.class, DuplicateDailyLogException.class})
    public ResponseEntity<ApiError> handleTrackerConflict(RuntimeException ex) {
        ApiError error = new ApiError(HttpStatus.CONFLICT.value(), "Conflict", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidationFailure(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getDefaultMessage()).findFirst().orElse("Request validation failed");
        ApiError error = new ApiError(HttpStatus.BAD_REQUEST.value(), "Bad Request", message);
        return ResponseEntity.badRequest().body(error);
    }

    @ExceptionHandler(TrainingFileTooLargeException.class)
    public ResponseEntity<ApiError> handleTrainingFileTooLarge(TrainingFileTooLargeException ex) {
        HttpStatusCode status = HttpStatusCode.valueOf(413);
        ApiError error = new ApiError(status.value(), "Payload Too Large", ex.getMessage());
        return ResponseEntity.status(status).body(error);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiError> handleUploadTooLarge(MaxUploadSizeExceededException ex) {
        HttpStatusCode status = HttpStatusCode.valueOf(413);
        ApiError error = new ApiError(status.value(), "Payload Too Large",
                "Uploaded file exceeds the configured maximum request size");
        return ResponseEntity.status(status).body(error);
    }

}
