package onon1101.lendingsystem.order.domain;


/**
 * 借閱紀錄引用的借閱者識別碼。
 */
public record BorrowerRefId(long value) {

    public BorrowerRefId {
        if (value <= 0) {
            throw new IllegalArgumentException(
                    "Borrower reference ID must be positive."
            );
        }
    }

    public static BorrowerRefId of(long value) {
        return new BorrowerRefId(value);
    }
}
