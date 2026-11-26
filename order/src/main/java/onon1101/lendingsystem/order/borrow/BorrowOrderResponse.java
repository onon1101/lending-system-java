package onon1101.lendingsystem.order.borrow;

import java.time.Instant;

public record BorrowOrderResponse(String orderId, String status, Instant borrowedAt) {}
