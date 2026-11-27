package onon1101.lendingsystem.order.approve;

import java.util.Objects;

public record ApproveOrderCommand(String orderId) {
    public ApproveOrderCommand {
        Objects.requireNonNull(orderId, "orderId must not be null");
    }
}
