package onon1101.lendingsystem.order.approve;

import java.time.Instant;

public record ApproveOrderResponse(
        String orderId, String status, Instant approvedAt, Instant dueAt) {}
