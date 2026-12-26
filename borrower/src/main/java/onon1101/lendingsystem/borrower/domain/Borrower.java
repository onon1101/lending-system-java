package onon1101.lendingsystem.borrower.domain;

import onon1101.lendingsystem.shared.domain.UserId;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * 借閱者 Domain Model。
 *
 * <p>每位借閱者皆屬於一位名單擁有者，
 * 並且可以選擇性地關聯系統使用者。</p>
 */
public final class Borrower {

    private final BorrowerId id;
    private final UserId ownerId;
    private final Instant createdAt;

    private UserId userId;
    private BorrowerDisplayName displayName;
    private Instant updatedAt;

    /**
     * 建構子。
     *
     * @param id 借閱者識別碼
     * @param ownerId 借閱者名單擁有者
     * @param userId 關聯的系統使用者，允許為 null
     * @param displayName 借閱者顯示名稱
     * @param createdAt 建立時間
     * @param updatedAt 更新時間
     */
    private Borrower(
            BorrowerId id,
            UserId ownerId,
            UserId userId,
            BorrowerDisplayName displayName,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(
                id,
                "Borrower ID must not be null.");

        this.ownerId = Objects.requireNonNull(
                ownerId,
                "Owner ID must not be null.");

        this.displayName = Objects.requireNonNull(
                displayName,
                "Borrower display name must not be null.");

        this.createdAt = Objects.requireNonNull(
                createdAt,
                "Created time must not be null.");

        this.updatedAt = Objects.requireNonNull(
                updatedAt,
                "Updated time must not be null.");

        if (ownerId.equals(userId)) {
            throw new BorrowerDomainException(
                    "Borrower must not be linked to the owner.");
        }

        if (updatedAt.isBefore(createdAt)) {
            throw new BorrowerDomainException(
                    "Updated time must not be before created time."
            );
        }

        this.userId = userId;
    }


    /**
     * 建立尚未關聯系統帳號的借閱者。
     */
    public static Borrower create(
            BorrowerId id,
            UserId ownerId,
            BorrowerDisplayName displayName,
            Instant now
    ) {
        return new Borrower(
                id,
                ownerId,
                null,
                displayName,
                now,
                now
        );
    }


    /**
     * 建立已關聯系統帳號的借閱者。
     */
    public static Borrower createLinked(
            BorrowerId id,
            UserId ownerId,
            UserId userId,
            BorrowerDisplayName displayName,
            Instant now
    ) {
        Objects.requireNonNull(
                userId,
                "Linked user ID must not be null.");

        return new Borrower(
                id,
                ownerId,
                userId,
                displayName,
                now,
                now
        );
    }


    /**
     * 從既有資料重建 Borrower。
     */
    public static Borrower restore(
            BorrowerId id,
            UserId ownerId,
            UserId userId,
            BorrowerDisplayName displayName,
            Instant createdAt,
            Instant updatedAt
    ) {
        return new Borrower(
                id,
                ownerId,
                userId,
                displayName,
                createdAt,
                updatedAt
        );
    }


    /**
     * 修改借閱者顯示名稱。
     */
    public void rename(
            BorrowerDisplayName newDisplayName,
            Instant now
    ) {
        Objects.requireNonNull(
                newDisplayName,
                "Borrower display name must not be null.");

        validateUpdateTime(now);

        if (displayName.equals(newDisplayName)) {
            return;
        }

        this.displayName = newDisplayName;
        this.updatedAt = now;
    }

    /**
     * 將借閱者關聯至系統使用者。
     */
    public void linkTo(
            UserId userId,
            Instant now
    ) {
        Objects.requireNonNull(
                userId,
                "Linked user ID must not be null.");

        validateUpdateTime(now);

        if (ownerId.equals(userId)) {
            throw new BorrowerDomainException(
                    "Borrower must not be linked to the owner.");
        }

        if (isLinked()) {
            throw new BorrowerDomainException(
                    "Borrower is already linked to a user.");
        }

        this.userId = userId;
        this.updatedAt = now;
    }


    /**
     * 是否已關聯系統使用者。
     */
    public boolean isLinked() {
        return userId != null;
    }

    /**
     * 是否屬於指定的名單擁有者。
     */
    public boolean isOwnedBy(UserId ownerId) {
        return this.ownerId.equals(ownerId);
    }

    /**
     * 是否關聯至指定的系統使用者。
     */
    public boolean isLinkedTo(UserId userId) {
        return this.userId != null
                && this.userId.equals(userId);
    }

    /**
     * 驗證更新時間。
     */
    private void validateUpdateTime(Instant now) {
        Objects.requireNonNull(
                now,
                "Updated time must not be null.");

        if (now.isBefore(updatedAt)) {
            throw new BorrowerDomainException(
                    "Updated time must not be before "
                            + "the previous updated time.");
        }
    }

    public BorrowerId id() {
        return id;
    }

    public UserId ownerId() {
        return ownerId;
    }

    public Optional<UserId> userId() {
        return Optional.ofNullable(userId);
    }

    public BorrowerDisplayName displayName() {
        return displayName;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }
}
