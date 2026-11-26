package onon1101.lendingsystem.order.reject;

import java.time.Instant;

public record RejectOrderResult(String orderId, String status, Instant closedAt) {}
