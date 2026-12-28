package onon1101.lendingsystem.order.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * 一筆通過領域規則驗證的手動借閱建立資料。
 *
 * <p>手動借閱由物品擁有者建立，
 * 建立時即代表物品已經實際借出。</p>
 */
public final class ManualLoan {

    private final ItemId itemId;

    private final LenderId lenderId;

    private final BorrowerReference borrower;

    private final ItemNameSnapshot itemNameSnapshot;

    private final LoanNote note;

    private final BorrowedAt borrowedAt;

    private final Instant createdAt;

    private ManualLoan(
            ItemId itemId,
            LenderId lenderId,
            BorrowerReference borrower,
            ItemNameSnapshot itemNameSnapshot,
            LoanNote note,
            BorrowedAt borrowedAt,
            Instant createdAt
    ) {
        this.itemId = Objects.requireNonNull(
                itemId,
                "Item ID must not be null."
        );

        this.lenderId = Objects.requireNonNull(
                lenderId,
                "Lender ID must not be null."
        );

        this.borrower = Objects.requireNonNull(
                borrower,
                "Borrower reference must not be null."
        );

        this.itemNameSnapshot = Objects.requireNonNull(
                itemNameSnapshot,
                "Item name snapshot must not be null."
        );

        this.note = Objects.requireNonNull(
                note,
                "Loan note must not be null."
        );

        this.borrowedAt = Objects.requireNonNull(
                borrowedAt,
                "Borrowed time must not be null."
        );

        this.createdAt = Objects.requireNonNull(
                createdAt,
                "Created time must not be null."
        );

        if (borrowedAt.value().isAfter(createdAt)) {
            throw ManualLoanDomainException.borrowedAtInFuture();
        }
    }

    /**
     * 建立手動借閱紀錄。
     *
     * @param itemId 物品識別碼
     * @param lenderId 實際操作者
     * @param itemOwnerId 物品擁有者
     * @param borrower 借閱者引用及名稱快照
     * @param itemNameSnapshot 物品名稱快照
     * @param note 借閱備註
     * @param borrowedAt 實際借出時間
     * @param now 系統建立時間
     */
    public static ManualLoan create(
            ItemId itemId,
            LenderId lenderId,
            LenderId itemOwnerId,
            BorrowerReference borrower,
            ItemNameSnapshot itemNameSnapshot,
            LoanNote note,
            BorrowedAt borrowedAt,
            Instant now
    ) {
        Objects.requireNonNull(
                lenderId,
                "Lender ID must not be null."
        );

        Objects.requireNonNull(
                itemOwnerId,
                "Item owner ID must not be null."
        );

        if (!lenderId.equals(itemOwnerId)) {
            throw ManualLoanDomainException.lenderNotItemOwner();
        }

        return new ManualLoan(
                itemId,
                lenderId,
                borrower,
                itemNameSnapshot,
                note,
                borrowedAt,
                now
        );
    }

    /**
     * 借閱來源固定為手動建立。
     */
    public LoanSource source() {
        return LoanSource.MANUAL;
    }

    /**
     * 手動借閱建立時固定為借出中。
     */
    public LoanStatus status() {
        return LoanStatus.BORROWED;
    }

    public ItemId itemId() {
        return itemId;
    }

    public LenderId lenderId() {
        return lenderId;
    }

    public BorrowerReference borrower() {
        return borrower;
    }

    public ItemNameSnapshot itemNameSnapshot() {
        return itemNameSnapshot;
    }

    public LoanNote note() {
        return note;
    }

    public BorrowedAt borrowedAt() {
        return borrowedAt;
    }

    public Instant createdAt() {
        return createdAt;
    }
}
