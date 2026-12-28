package onon1101.lendingsystem.order.list;

import java.time.Instant;
import java.time.LocalDate;

public record ListedOrder(
        String direction,
        String orderId,
        String itemId,
        String itemName,
        String borrowerId,
        String borrowerRefId,
        String borrowerUsername,
        String borrowerDisplayName,
        String lenderId,
        String lenderUsername,
        String source,
        String status,
        LocalDate plannedBorrowDate,
        LocalDate plannedReturnDate,
        Instant requestedAt,
        Instant borrowedAt,
        Instant returnedAt,
        Instant createdAt) {}
