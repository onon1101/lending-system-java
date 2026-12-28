package onon1101.lendingsystem.order.manual;

import java.time.Instant;
import java.util.Objects;
import java.util.regex.Pattern;

import onon1101.lendingsystem.order.domain.BorrowerRefId;
import onon1101.lendingsystem.order.domain.ItemId;
import onon1101.lendingsystem.shared.command.Command;

public record CreateManualLoanCommand(
        String idempotencyKey,
        ItemId itemId,
        BorrowerRefId borrowerRefId,
        Instant borrowedAt,
        Instant returnedAt,
        String note
) implements Command {

    private static final Pattern KEY_PATTERN =
            Pattern.compile("^[A-Za-z0-9._:-]{1,128}$");

    public static boolean isValidIdempotencyKey(String key) {
        return key != null && KEY_PATTERN.matcher(key).matches();
    }

    public CreateManualLoanCommand {

        Objects.requireNonNull(
                idempotencyKey,
                "Idempotency key must not be null."
        );

        if (!isValidIdempotencyKey(idempotencyKey)) {
            throw new IllegalArgumentException(
                    "Invalid idempotency key."
            );
        }

        Objects.requireNonNull(
                itemId,
                "Item ID must not be null."
        );

        Objects.requireNonNull(
                borrowerRefId,
                "Borrower reference ID must not be null."
        );
    }
}
