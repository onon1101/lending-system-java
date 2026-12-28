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

    private final ReturnedAt returnedAt;

    private final Instant createdAt;

    private ManualLoan(
            ItemId itemId,
            LenderId lenderId,
            BorrowerReference borrower,
            ItemNameSnapshot itemNameSnapshot,
            LoanNote note,
            BorrowedAt borrowedAt,
            ReturnedAt returnedAt,
            Instant createdAt
    ) {
        this.itemId = Objects.requireNonNull(itemId);
        this.lenderId = Objects.requireNonNull(lenderId);
        this.borrower = Objects.requireNonNull(borrower);

        this.itemNameSnapshot = Objects.requireNonNull(
                itemNameSnapshot
        );

        this.note = Objects.requireNonNull(note);
        this.borrowedAt = Objects.requireNonNull(borrowedAt);
        this.returnedAt = returnedAt;
        this.createdAt = Objects.requireNonNull(createdAt);

        if (borrowedAt.value().isAfter(createdAt)) {
            throw ManualLoanDomainException
                    .borrowedAtInFuture();
        }

        if (returnedAt != null) {
            if (returnedAt.value().isBefore(borrowedAt.value())) {
                throw ManualLoanDomainException
                        .returnedAtBeforeBorrowedAt();
            }

            if (returnedAt.value().isAfter(createdAt)) {
                throw ManualLoanDomainException
                        .returnedAtInFuture();
            }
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
     * @param returnedAt 實際歸還時間，未歸還時為 null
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
            ReturnedAt returnedAt,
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
                returnedAt,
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
     * 依實際歸還時間決定借閱狀態。
     */
    public LoanStatus status() {
        return returnedAt == null ? LoanStatus.BORROWED : LoanStatus.RETURNED;
    }

    public Instant returnedAt() {
        return returnedAt == null ? null : returnedAt.value();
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
