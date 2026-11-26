package onon1101.lendingsystem.order.cancel;

import java.time.Instant;

public record CancelOrderResult(String orderId, String status, Instant closedAt) {}
