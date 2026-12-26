package onon1101.lendingsystem.user.borrower.error;

import onon1101.lendingsystem.web.response.ApiResponse;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(
        basePackages = "onon1101.lendingsystem.user.borrower"
)
public class BorrowerExceptionHandler {

    @ExceptionHandler(BorrowerNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotFound(
            BorrowerNotFoundException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.failure(
                        HttpStatus.NOT_FOUND,
                        "Borrower.NotFound"
                ));
    }

    @ExceptionHandler(InvalidBorrowerNameException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidName(
            InvalidBorrowerNameException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.failure(
                        HttpStatus.BAD_REQUEST,
                        "Borrower.InvalidDisplayName"
                ));
    }
}
