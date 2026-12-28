package onon1101.lendingsystem.order.list;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import onon1101.lendingsystem.web.pagination.PaginationResponse;

public record ListOrderResponse(List<OrderResponse> orders, PaginationResponse pagination) {
    public ListOrderResponse {
        orders = List.copyOf(orders);
    }

    public static ListOrderResponse from(ListOrderResult result) {
        List<OrderResponse> orders = result.orders().stream().map(OrderResponse::from).toList();

        PaginationResponse pagination =
                new PaginationResponse(result.page(), result.size(), result.hasNext());

        return new ListOrderResponse(orders, pagination);
    }

    public record OrderResponse(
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
            Instant createdAt) {
        public static OrderResponse from(ListedOrder order) {
            return new OrderResponse(
                    order.direction(),
                    order.orderId(),
                    order.itemId(),
                    order.itemName(),
                    order.borrowerId(),
                    order.borrowerRefId(),
                    order.borrowerUsername(),
                    order.borrowerDisplayName(),
                    order.lenderId(),
                    order.lenderUsername(),
                    order.source(),
                    order.status(),
                    order.plannedBorrowDate(),
                    order.plannedReturnDate(),
                    order.requestedAt(),
                    order.borrowedAt(),
                    order.returnedAt(),
                    order.createdAt());
        }
    }
}
