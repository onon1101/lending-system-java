package onon1101.lendingsystem.item.error;


import onon1101.lendingsystem.item.domain.ItemDomainException;

import onon1101.lendingsystem.web.response.ApiResponse;

import org.apache.logging.log4j.core.config.Order;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class ItemExceptionHandler {

    @ExceptionHandler(ItemDomainException.class)
    public ResponseEntity<ApiResponse<Void>> handleItemDomainException(
            ItemDomainException exception) {

        return ResponseEntity.badRequest()
                .body(ApiResponse.failure(
                        HttpStatus.BAD_REQUEST,
                        "Item.InvalidRequest"));
    }
}
