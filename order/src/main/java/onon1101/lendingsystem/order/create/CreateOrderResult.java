package onon1101.lendingsystem.order.create;

import java.time.LocalDate;
import onon1101.lendingsystem.shared.command.CommandResult;

public record CreateOrderResult(
        String orderId, Status status, LocalDate plannedBorrowDate, LocalDate plannedReturnDate)
        implements CommandResult {

    public enum Status {
        PENDING("pending");

        private final String value;

        Status(String value) {
            this.value = value;
        }

        public String value() {
            return value;
        }
    }
}
