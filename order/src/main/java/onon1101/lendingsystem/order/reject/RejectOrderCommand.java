package onon1101.lendingsystem.order.reject;

import java.util.Objects;

public record RejectOrderCommand(String orderId) {

    public RejectOrderCommand {
        Objects.requireNonNull(orderId, "orderId must not be null");
    }
}
