package onon1101.lendingsystem.order.cancel;

import java.util.Objects;

public record CancelOrderCommand(String orderId) {

    public CancelOrderCommand {
        Objects.requireNonNull(orderId, "orderId must not be null");
    }
}
