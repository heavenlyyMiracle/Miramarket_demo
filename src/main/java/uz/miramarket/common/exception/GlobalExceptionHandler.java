package uz.miramarket.common.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import uz.miramarket.auth.exception.InvalidTokenException;
import uz.miramarket.auth.exception.UserBlockedException;
import uz.miramarket.auth.exception.UsernameOrEmailTakenException;
import uz.miramarket.catalog.exception.SlugAlreadyTakenException;
import uz.miramarket.listing.exception.ListingForbiddenException;
import uz.miramarket.listing.exception.ListingModerationException;
import uz.miramarket.payment.exception.IdempotencyConflictException;
import uz.miramarket.payment.exception.PaymentConflictException;
import uz.miramarket.user.exception.AvatarException;
import uz.miramarket.user.exception.AvatarNotFoundException;
import uz.miramarket.user.exception.EmailChangeException;
import uz.miramarket.user.exception.InvalidAvatarException;
import uz.miramarket.user.exception.PasswordChangeException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ValidationErrorDTO> handleMethodArgumentNotValidException(
            MethodArgumentNotValidException ex) {

        Map<String, String> errors = new HashMap<>();

        ex.getBindingResult().getFieldErrors().forEach(error ->
                errors.putIfAbsent(error.getField(), error.getDefaultMessage()));

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new ValidationErrorDTO("VALIDATION_ERROR", errors));
    }

    @ExceptionHandler(ItemNotFoundException.class)
    public ResponseEntity<ErrorResponseDTO> handleItemNotFoundException(
            ItemNotFoundException ex, HttpServletRequest request) {
        return error(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    @ExceptionHandler(ListingForbiddenException.class)
    public ResponseEntity<ErrorResponseDTO> handleListingForbidden(
            ListingForbiddenException ex, HttpServletRequest request) {
        return error(HttpStatus.FORBIDDEN, ex.getMessage(), request);
    }

    @ExceptionHandler(ListingModerationException.class)
    public ResponseEntity<ErrorResponseDTO> handleListingModeration(
            ListingModerationException ex, HttpServletRequest request) {
        return error(HttpStatus.CONFLICT, ex.getMessage(), request);
    }

    @ExceptionHandler(InvalidTokenException.class)
    public ResponseEntity<ErrorResponseDTO> handleInvalidTokenException(
            InvalidTokenException ex, HttpServletRequest request) {
        return error(HttpStatus.UNAUTHORIZED, ex.getMessage(), request);
    }

    @ExceptionHandler({EmailChangeException.class, PasswordChangeException.class})
    public ResponseEntity<ErrorResponseDTO> handleAccountChange(
            RuntimeException ex, HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    @ExceptionHandler({UsernameOrEmailTakenException.class, SlugAlreadyTakenException.class})
    public ResponseEntity<ErrorResponseDTO> handleTaken(
            RuntimeException ex, HttpServletRequest request) {
        return error(HttpStatus.CONFLICT, ex.getMessage(), request);
    }

    @ExceptionHandler(UserBlockedException.class)
    public ResponseEntity<ErrorResponseDTO> handleUserBlocked(
            UserBlockedException ex, HttpServletRequest request) {
        return error(HttpStatus.FORBIDDEN, ex.getMessage(), request);
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponseDTO> handleOptimisticLock(
            ObjectOptimisticLockingFailureException ex, HttpServletRequest request) {
        return error(HttpStatus.CONFLICT, "Resource was modified concurrently", request);
    }

    public ResponseEntity<ErrorResponseDTO> error(
            HttpStatus status, String message, HttpServletRequest request) {
        return ResponseEntity.status(status)
                .body(new ErrorResponseDTO(status.value(), message, request.getRequestURI()));
    }

    @ExceptionHandler(InvalidAvatarException.class)
    public ResponseEntity<String> handleInvalidAvatar(InvalidAvatarException e) {
        return ResponseEntity.badRequest().body(e.getMessage());
    }

    @ExceptionHandler(AvatarException.class)
    public ResponseEntity<String> handleAvatarException(AvatarException e) {
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(e.getMessage());
    }

    @ExceptionHandler(AvatarNotFoundException.class)
    public ResponseEntity<String> handleAvatarNotFoundException(AvatarNotFoundException e) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(e.getMessage());
    }

    @ExceptionHandler({IdempotencyConflictException.class, PaymentConflictException.class })
    public ResponseEntity<ErrorResponseDTO> handleIdempotencyConflictException(IdempotencyConflictException e,  HttpServletRequest request) {

        ErrorResponseDTO dto = new ErrorResponseDTO(409, e.getMessage(), request.getRequestURI());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(dto);
    }



}
