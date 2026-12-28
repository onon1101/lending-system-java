package onon1101.lendingsystem.borrower.domain;

/**
 * 借閱者所關聯的系統帳號識別碼。
 */
@org.springframework.modulith.NamedInterface("contracts")
public record LinkedUserId(long value) {

    public LinkedUserId {
        if (value <= 0) {
            throw new IllegalArgumentException(
                    "Linked user ID must be positive");
        }
    }

    public static LinkedUserId of(long value) {
        return new LinkedUserId(value);
    }
}
