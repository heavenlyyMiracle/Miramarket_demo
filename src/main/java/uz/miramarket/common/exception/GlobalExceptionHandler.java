package uz.miramarket.common.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import uz.miramarket.auth.api.AuthController;
import uz.miramarket.auth.exception.InvalidTokenException;
import uz.miramarket.auth.exception.UserBlockedException;
import uz.miramarket.auth.exception.UsernameOrEmailTakenException;
import uz.miramarket.catalog.exception.SlugAlreadyTakenException;
import uz.miramarket.listing.exception.ListingForbiddenException;
import uz.miramarket.listing.exception.ListingModerationException;
import uz.miramarket.payment.exception.IdempotencyConflictException;
import uz.miramarket.payment.exception.PaymentConflictException;
import uz.miramarket.payment.exception.PaymentNotFoundException;
import uz.miramarket.payment.exception.PaymentProviderException;
import uz.miramarket.user.exception.AvatarException;
import uz.miramarket.user.exception.AvatarNotFoundException;
import uz.miramarket.user.exception.InvalidAvatarException;
import uz.miramarket.wallet.exception.WalletNotFoundException;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> handleMethodArgumentNotValidException(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        if (ex.getParameter().getContainingClass() == AuthController.class) {
            return error(HttpStatus.BAD_REQUEST, "Invalid authentication data", request);
        }

        Map<String, String> errors = new HashMap<>();

        ex.getBindingResult().getFieldErrors().forEach(error ->
                errors.putIfAbsent(error.getField(), error.getDefaultMessage()));

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new ValidationErrorDTO("VALIDATION_ERROR", errors));
    }

    @ExceptionHandler({ItemNotFoundException.class, OrderNotFoundException.class, ChatNotFoundException.class,
            FrozenMoneyNotFoundException.class, WalletNotFoundException.class, PaymentNotFoundException.class,
            ImageNotFoundException.class, AvatarNotFoundException.class})
    public ResponseEntity<ErrorResponseDTO> handleItemNotFoundException(
            RuntimeException ex, HttpServletRequest request) {
        return error(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    @ExceptionHandler({ListingForbiddenException.class, OrderForbiddenException.class,
            ChatForbiddenException.class, ReviewForbiddenException.class, SelfPurchaseException.class,
            SelfChatException.class, UserBlockedException.class})
    public ResponseEntity<ErrorResponseDTO> handleForbidden(
            RuntimeException ex, HttpServletRequest request) {
        return error(HttpStatus.FORBIDDEN, ex.getMessage(), request);
    }

    @ExceptionHandler({ListingModerationException.class, ListingConflictException.class,
            OrderAlreadyDeliveredException.class, OrderStatusConflictException.class, FrozenMoneyConflictException.class,
            ReviewAlreadyExistsException.class, UsernameOrEmailTakenException.class, SlugAlreadyTakenException.class,
            IdempotencyConflictException.class, PaymentConflictException.class, InsufficientBalanceException.class})
    public ResponseEntity<ErrorResponseDTO> handleConflict(
            RuntimeException ex, HttpServletRequest request) {
        return error(HttpStatus.CONFLICT, ex.getMessage(), request);
    }

    @ExceptionHandler(InvalidTokenException.class)
    public ResponseEntity<ErrorResponseDTO> handleInvalidTokenException(
            InvalidTokenException ex, HttpServletRequest request) {
        return error(HttpStatus.UNAUTHORIZED, ex.getMessage(), request);
    }

    @ExceptionHandler({InvalidAvatarException.class, InvalidImageException.class, InvalidOrderStatusException.class})
    public ResponseEntity<ErrorResponseDTO> handleBadRequest(
            RuntimeException ex, HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    @ExceptionHandler(ChatCreationConflictException.class)
    public ResponseEntity<ErrorResponseDTO> handleChatCreationConflict(HttpServletRequest request) {
        return error(HttpStatus.CONFLICT, "Chat creation conflict", request);
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponseDTO> handleOptimisticLock(
            ObjectOptimisticLockingFailureException ex, HttpServletRequest request) {
        return error(HttpStatus.CONFLICT, "Resource was modified concurrently", request);
    }

    @ExceptionHandler({MissingServletRequestPartException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<ErrorResponseDTO> handleInvalidRequest(HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST, "Invalid request body", request);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponseDTO> handleUploadSize(HttpServletRequest request) {
        return error(HttpStatus.CONTENT_TOO_LARGE, "Upload too large", request);
    }

    @ExceptionHandler(AvatarException.class)
    public ResponseEntity<ErrorResponseDTO> handleAvatarException(AvatarException e, HttpServletRequest request) {
        return error(HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage(), request);
    }

    @ExceptionHandler(ImageStorageException.class)
    public ResponseEntity<ErrorResponseDTO> handleImageStorage(HttpServletRequest request) {
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to save image", request);
    }

    @ExceptionHandler(PaymentProviderException.class)
    public ResponseEntity<ErrorResponseDTO> handlePaymentProvider(HttpServletRequest request) {
        return error(HttpStatus.BAD_GATEWAY, "Payment provider error", request);
    }

    private ResponseEntity<ErrorResponseDTO> error(
            HttpStatus status, String message, HttpServletRequest request) {
        return ResponseEntity.status(status)
                .body(new ErrorResponseDTO(status.value(), message, request.getRequestURI()));
    }
}
