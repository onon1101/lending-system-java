package onon1101.lendingsystem.order.returnOrder;

import java.time.Instant;

public record ReturnOrderResponse(String orderId, String status, Instant returnedAt) {}
