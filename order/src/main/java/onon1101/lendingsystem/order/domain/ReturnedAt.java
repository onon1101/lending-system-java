package onon1101.lendingsystem.order.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * 手動借閱的實際歸還時間。
 */
public final class ReturnedAt {

    private final Instant value;

    private ReturnedAt(
            Instant value
    ) {
        this.value = Objects.requireNonNull(
                value,
                "Returned time must not be null."
        );
    }

    public static ReturnedAt of(
            Instant returnedAt,
            Instant borrowedAt,
            Instant now
    ) {
        Objects.requireNonNull(
                returnedAt,
                "Returned time must not be null."
        );

        Objects.requireNonNull(
                now,
                "Current time must not be null."
        );

        if (borrowedAt == null) {
            throw ManualLoanDomainException.borrowedAtRequired();
        }

        if (returnedAt.isAfter(now)) {
            throw ManualLoanDomainException
                    .returnedAtInFuture();
        }

        if (returnedAt.isBefore(borrowedAt)) {
            throw ManualLoanDomainException
                    .returnedAtBeforeBorrowedAt();
        }

        return new ReturnedAt(returnedAt);
    }

    public Instant value() {
        return value;
    }

    @Override
    public boolean equals(Object other) {
        return this == other
                || other instanceof ReturnedAt that
                && value.equals(that.value);
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
