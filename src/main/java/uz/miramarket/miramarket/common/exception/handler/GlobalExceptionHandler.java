package uz.miramarket.miramarket.common.exception.handler;

import org.apache.coyote.Response;
import uz.miramarket.miramarket.common.exception.exceptions.InvalidTokenException;
import uz.miramarket.miramarket.common.exception.exceptions.ItemNotFoundException;
import uz.miramarket.miramarket.common.exception.dto.ErrorResponseDTO;
import uz.miramarket.miramarket.common.exception.dto.ValidationErrorDTO;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import uz.miramarket.miramarket.common.exception.exceptions.UserBlockedException;
import uz.miramarket.miramarket.common.exception.exceptions.UsernameOrEmailTakenException;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ItemNotFoundException.class)
    public ResponseEntity<ErrorResponseDTO> handleItemNotFoundException(ItemNotFoundException ex) {

        String message = ex.getMessage();

        ErrorResponseDTO error = new ErrorResponseDTO(HttpStatus.NOT_FOUND.name(), message);

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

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

    @ExceptionHandler(InvalidTokenException.class)
    public ResponseEntity<ErrorResponseDTO> handleInvalidTokenException(InvalidTokenException ex) {
        String message = ex.getMessage();
        ErrorResponseDTO error = new ErrorResponseDTO(HttpStatus.UNAUTHORIZED.name(), message);

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
    }


    @ExceptionHandler(UsernameOrEmailTakenException.class)
    public ResponseEntity<ErrorResponseDTO> handleTaken(UsernameOrEmailTakenException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponseDTO("USERNAME_OR_EMAIL_TAKEN", ex.getMessage()));
    }


    @ExceptionHandler(UserBlockedException.class)
    public ResponseEntity<ErrorResponseDTO> handleUserBlocked(UserBlockedException ex) {
        String message = ex.getMessage();
        ErrorResponseDTO error = new ErrorResponseDTO(HttpStatus.FORBIDDEN.name(), message);
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
    }


}
