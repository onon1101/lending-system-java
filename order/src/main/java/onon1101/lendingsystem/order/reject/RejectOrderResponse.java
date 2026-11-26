package onon1101.lendingsystem.order.reject;

import java.time.Instant;

public record RejectOrderResponse(String orderId, String status, Instant closedAt) {}
