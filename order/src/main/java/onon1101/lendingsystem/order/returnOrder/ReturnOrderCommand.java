package onon1101.lendingsystem.order.returnOrder;

import java.util.Objects;

public record ReturnOrderCommand(String orderId) {

    public ReturnOrderCommand {
        Objects.requireNonNull(orderId, "orderId must not be null");
    }
}
