package onon1101.lendingsystem.shared.domain;

/**
 * 系統使用者識別碼。
 */
public record UserId(long value) {

    public UserId {
        if (value <= 0) {
            throw new IllegalArgumentException(
                    "User ID must be positive."
            );
        }
    }

    public static UserId of(long value) {
        return new UserId(value);
    }
}
