package onon1101.lendingsystem.order.cancel;

import java.time.Instant;

public record CancelOrderResponse(String orderId, String status, Instant closedAt) {}
