package onon1101.lendingsystem.borrower.domain;

/**
 * 借閱者名單擁有者識別碼。
 */
@org.springframework.modulith.NamedInterface("contracts")
public record OwnerId(long value) {

    public OwnerId {
        if (value <= 0) {
            throw new IllegalArgumentException(
                    "Owner ID must be positive."
            );
        }
    }

    public static OwnerId of(long value) {
        return new OwnerId(value);
    }
}
