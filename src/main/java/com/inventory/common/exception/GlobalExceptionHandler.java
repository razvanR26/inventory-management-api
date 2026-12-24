package com.inventory.common.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.sql.SQLException;
import java.time.Instant;
import java.util.*;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @Override
    @NullMarked
    protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException e,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {
        List<FieldError> errorList = e.getBindingResult().getFieldErrors();
        Map<String, List<String>> validationErrors = new HashMap<>();
        for (FieldError fieldError: errorList) {
            if(fieldError.getDefaultMessage() != null) {
                List<String> currentFieldMessages = validationErrors.computeIfAbsent(fieldError.getField(), (s) -> new ArrayList<>());
                currentFieldMessages.add(fieldError.getDefaultMessage());
            }
        }
        if(validationErrors.isEmpty()) {
            validationErrors = null;
        }
        ApiErrorResponse errorResponse = new ApiErrorResponse(
                Instant.now(),
                status.value(),
                HttpStatus.BAD_REQUEST.getReasonPhrase(),
                "Validation failed",
                extractRequestUri(request),
                validationErrors);
        return handleExceptionInternal(e, errorResponse, headers, status, request);
    }

    @Override
    @NullMarked
    protected @Nullable ResponseEntity<Object> handleExceptionInternal(Exception ex, @Nullable Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        String message = "The request could not be processed";
        if(body instanceof ApiErrorResponse) {
            return super.handleExceptionInternal(ex, body, headers, statusCode, request);
        }
        switch (statusCode.value()) {
            case 400 -> message = "The request is invalid or malformed";
            case 404 -> message = "The requested resource was not found";
            case 405 -> message = "The HTTP method is not supported for this endpoint";
            case 406 -> message = "The requested response media type is not acceptable";
            case 413 -> message = "The request content exceeds the allowed size";
            case 415 -> message = "The request media type is not supported";
            case 500 -> message = "An unexpected internal server error occurred";
        }
        ApiErrorResponse errorResponse = new ApiErrorResponse(
                Instant.now(),
                statusCode.value(),
                fromErrorCodeToErrorName(statusCode),
                message,
                extractRequestUri(request),
                null
        );
        return super.handleExceptionInternal(ex, errorResponse, headers, statusCode, request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> dataIntegrityViolationHandler(DataIntegrityViolationException e, HttpServletRequest request) {
        Throwable cause = e.getCause();
        while(!(cause instanceof SQLException) && cause != null) {
            cause = cause.getCause();
        }
        if(cause instanceof SQLException sqlException) {
            if("23505".equals(sqlException.getSQLState())) {
                return buildError(HttpStatus.CONFLICT, "A resource with the supplied values already exists", request, null);
            }
        }
        log.error("Database constraint violated while processing request: {}", request.getRequestURI(), e);
        return buildError(HttpStatus.INTERNAL_SERVER_ERROR, "Database constraint violated", request, null);
    }

    @ExceptionHandler({EntityAlreadyExistsException.class, InvalidStateTransitionException.class})
    public ResponseEntity<ApiErrorResponse> conflictHandler(RuntimeException e, HttpServletRequest request) {
        return buildError(HttpStatus.CONFLICT, e.getMessage(), request, null);
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ApiErrorResponse> optimisticLockingHandler(OptimisticLockingFailureException e, HttpServletRequest request) {
        return buildError(HttpStatus.CONFLICT, "The resource was modified by another operation. Please retry your request", request, null);
    }

    @ExceptionHandler(UnprocessableContentException.class)
    public ResponseEntity<ApiErrorResponse> unprocessableContentHandler(UnprocessableContentException e, HttpServletRequest request) {
        return buildError(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage(), request, null);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiErrorResponse> methodParametersValidationHandler(ConstraintViolationException e, HttpServletRequest request) {
        Set<ConstraintViolation<?>> constraintViolationSet = e.getConstraintViolations();
        Map<String, List<String>> violationErrors = new HashMap<>();
        for (ConstraintViolation<?> constraintViolation: constraintViolationSet) {
                Iterator<Path.Node> pathIterator = constraintViolation.getPropertyPath().iterator();
                String node = "";
                while(pathIterator.hasNext()) {
                    node = pathIterator.next().getName();
                }
                if(!node.isEmpty()) {
                    List<String> currentViolationMessage = violationErrors.computeIfAbsent(node, (s) -> new ArrayList<>());
                    currentViolationMessage.add(constraintViolation.getMessage());
                }
        }
        if(violationErrors.isEmpty()) {
            violationErrors = null;
        }
        return buildError(HttpStatus.BAD_REQUEST, "Validation failed", request, violationErrors);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> resourceNotFoundHandler(ResourceNotFoundException e, HttpServletRequest request) {
        return buildError(HttpStatus.NOT_FOUND, e.getMessage(), request, null);
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ApiErrorResponse> invalidRequestHandler(InvalidRequestException e, HttpServletRequest request) {
        return buildError(HttpStatus.BAD_REQUEST, e.getMessage(), request, null);
    }

    @ExceptionHandler({EntityAlreadyActiveException.class, EntityAlreadyDeactivatedException.class, InvalidSortException.class})
    public ResponseEntity<ApiErrorResponse> commonBadRequestHandler(RuntimeException e, HttpServletRequest request) {
        return buildError(HttpStatus.BAD_REQUEST, e.getMessage(), request, null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> unexpectedExceptionHandler(Exception e, HttpServletRequest request) {
        log.error("Unexpected error while processing request: {}", request.getRequestURI(), e);
        return buildError(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected internal server error occurred", request, null);
    }

    private ResponseEntity<ApiErrorResponse> buildError(HttpStatus httpStatus, String message, HttpServletRequest request, Map<String, List<String>> fieldErrors) {
        ApiErrorResponse errorResponse = new ApiErrorResponse(
                Instant.now(),
                httpStatus.value(),
                httpStatus.getReasonPhrase(),
                message,
                request.getRequestURI(),
                fieldErrors
        );
        return ResponseEntity.status(httpStatus).body(errorResponse);
    }

    private String extractRequestUri(WebRequest request) {
        if(request instanceof ServletWebRequest servletWebRequest) {
            return servletWebRequest.getRequest().getRequestURI();
        }
        throw new IllegalStateException("Unexpected type of web request in the current architecture");
    }

    private String fromErrorCodeToErrorName(HttpStatusCode statusCode) {
        HttpStatus status = HttpStatus.resolve(statusCode.value());
        if(status == null) {
            return "HttpError " + statusCode.value();
        }
        return status.getReasonPhrase();
    }
}