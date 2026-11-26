package onon1101.lendingsystem.order.borrow;

import java.util.Objects;

public record BorrowOrderCommand(String orderId) {

    public BorrowOrderCommand {
        Objects.requireNonNull(orderId, "orderId must not be null");
    }
}
