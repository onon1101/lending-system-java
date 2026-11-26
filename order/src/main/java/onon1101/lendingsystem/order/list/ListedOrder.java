package onon1101.lendingsystem.order.list;

import java.time.Instant;
import java.time.LocalDate;

public record ListedOrder(
        String orderId,
        String itemId,
        String itemName,
        String borrowerId,
        String borrowerUsername,
        String lenderId,
        String lenderUsername,
        String status,
        LocalDate plannedBorrowDate,
        LocalDate plannedReturnDate,
        Instant requestedAt) {}
