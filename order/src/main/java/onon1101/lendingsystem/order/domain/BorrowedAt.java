package onon1101.lendingsystem.order.domain;


import java.time.Instant;
import java.util.Objects;

/**
 * 實際借出時間。
 */
public final class BorrowedAt {

    private final Instant value;

    private BorrowedAt(Instant value) {
        this.value = Objects.requireNonNull(
                value,
                "Borrowed time must not be null."
        );
    }

    /**
     * 建立手動借閱的借出時間。
     *
     * @param borrowedAt 使用者指定的借出時間，允許為 null
     * @param now 系統目前時間
     */
    public static BorrowedAt of(
            Instant borrowedAt,
            Instant now
    ) {
        Objects.requireNonNull(
                now,
                "Current time must not be null."
        );

        Instant effectiveTime =
                borrowedAt == null
                        ? now
                        : borrowedAt;

        if (effectiveTime.isAfter(now)) {
            throw ManualLoanDomainException.borrowedAtInFuture();
        }

        return new BorrowedAt(effectiveTime);
    }

    /**
     * 使用目前時間作為借出時間。
     */
    public static BorrowedAt now(Instant now) {
        return of(now, now);
    }

    public Instant value() {
        return value;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }

        return other instanceof BorrowedAt that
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
