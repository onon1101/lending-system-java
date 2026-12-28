package onon1101.lendingsystem.order.domain;

/**
 * 發起借閱申請的系統使用者識別碼。
 */
@org.springframework.modulith.NamedInterface("contracts")
public record BorrowerUserId(long value) {

    public BorrowerUserId {
        if (value <= 0) {
            throw new IllegalArgumentException(
                    "Borrower user ID must be positive."
            );
        }
    }

    public static BorrowerUserId of(long value) {
        return new BorrowerUserId(value);
    }
}
