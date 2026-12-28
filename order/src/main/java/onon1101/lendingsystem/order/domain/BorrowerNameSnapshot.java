package onon1101.lendingsystem.order.domain;

/**
 * 借閱當下的借閱者名稱快照。
 *
 * <p>建立借閱紀錄後，借閱者顯示名稱的變更
 * 不應影響已保存的歷史名稱。</p>
 */
@org.springframework.modulith.NamedInterface("contracts")
public record BorrowerNameSnapshot(String value) {

    private static final int MAX_LENGTH = 100;

    public BorrowerNameSnapshot {

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Borrower name snapshot must not be blank."
            );
        }

        value = value.strip();

        if (value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException(
                    "Borrower name snapshot must not exceed "
                    + MAX_LENGTH
                    + " characters."
            );
        }
    }

    public static BorrowerNameSnapshot of(String value) {
        return new BorrowerNameSnapshot(value);
    }
}
