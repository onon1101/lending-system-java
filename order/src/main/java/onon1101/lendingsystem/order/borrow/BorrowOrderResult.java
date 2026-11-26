package onon1101.lendingsystem.order.borrow;

import java.time.Instant;

public record BorrowOrderResult(String orderId, String status, Instant borrowedAt) {}
