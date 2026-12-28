package onon1101.lendingsystem.order.domain;

import java.util.Objects;

/**
 * 借閱紀錄狀態。
 */
public enum LoanStatus {

    /**
     * 等待審核。
     */
    PENDING("pending"),

    /**
     * 已核准，尚未借出。
     */
    APPROVED("approved"),

    /**
     * 已借出。
     */
    BORROWED("borrowed"),

    /**
     * 已歸還。
     */
    RETURNED("returned"),

    /**
     * 已拒絕。
     */
    REJECTED("rejected"),

    /**
     * 已取消。
     */
    CANCELLED("cancelled");

    private final String value;

    LoanStatus(String value) {
        this.value = value;
    }

    /**
     * 取得資料庫儲存值。
     */
    public String value() {
        return value;
    }

    /**
     * 從資料庫儲存值還原借閱狀態。
     */
    public static LoanStatus fromValue(String value) {
        Objects.requireNonNull(
                value,
                "Loan status must not be null."
        );

        return switch (value) {
            case "pending" -> PENDING;
            case "approved" -> APPROVED;
            case "borrowed" -> BORROWED;
            case "returned" -> RETURNED;
            case "rejected" -> REJECTED;
            case "cancelled" -> CANCELLED;

            default -> throw new IllegalArgumentException(
                    "Unknown loan status: " + value
            );
        };
    }

    /**
     * 是否占用物品的借閱資格。
     */
    public boolean isActive() {
        return this == APPROVED
                || this == BORROWED;
    }

    /**
     * 是否為已結束的借閱紀錄。
     */
    public boolean isClosed() {
        return this == RETURNED
                || this == REJECTED
                || this == CANCELLED;
    }

    /**
     * 是否已實際發生借閱行為。
     */
    public boolean hasBeenBorrowed() {
        return this == BORROWED
                || this == RETURNED;
    }

    /**
     * 是否可以歸還。
     */
    public boolean canReturn() {
        return this == BORROWED;
    }
}
