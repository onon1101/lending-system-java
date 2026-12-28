package onon1101.lendingsystem.order.domain;

/**
 * 出借者識別碼。
 */
@org.springframework.modulith.NamedInterface("contracts")
public record LenderId(long value) {

    public LenderId {
        if (value <= 0) {
            throw new IllegalArgumentException("Lender ID must be positive");
        }
    }

    public static LenderId of(long value) {
        return new LenderId(value);
    }
}
