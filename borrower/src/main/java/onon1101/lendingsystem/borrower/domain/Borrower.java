package onon1101.lendingsystem.borrower.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * 借閱者領域模型。
 */
public final class Borrower {

    private final BorrowerId id;
    private final OwnerId ownerId;
    private final Instant createdAt;

    private LinkedUserId userId;
    private BorrowerDisplayName displayName;
    private Instant updatedAt;

    private Borrower(
            BorrowerId id,
            OwnerId ownerId,
            LinkedUserId userId,
            BorrowerDisplayName displayName,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(
                id,
                "Borrower ID must not be null."
        );

        this.ownerId = Objects.requireNonNull(
                ownerId,
                "Owner ID must not be null."
        );

        this.displayName = Objects.requireNonNull(
                displayName,
                "Borrower display name must not be null."
        );

        this.createdAt = Objects.requireNonNull(
                createdAt,
                "Created time must not be null."
        );

        this.updatedAt = Objects.requireNonNull(
                updatedAt,
                "Updated time must not be null."
        );

        validateLinkedUser(userId);

        if (updatedAt.isBefore(createdAt)) {
            throw new BorrowerDomainException(
                    "Updated time must not be before created time."
            );
        }

        this.userId = userId;
    }

    /**
     * 建立未關聯系統帳號的借閱者。
     */
    public static Borrower create(
            BorrowerId id,
            OwnerId ownerId,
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
            OwnerId ownerId,
            LinkedUserId userId,
            BorrowerDisplayName displayName,
            Instant now
    ) {
        Objects.requireNonNull(
                userId,
                "Linked user ID must not be null."
        );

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
     * 從既有資料還原借閱者。
     */
    public static Borrower restore(
            BorrowerId id,
            OwnerId ownerId,
            LinkedUserId userId,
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
     * 修改顯示名稱。
     */
    public void rename(
            BorrowerDisplayName newDisplayName,
            Instant now
    ) {
        Objects.requireNonNull(
                newDisplayName,
                "Borrower display name must not be null."
        );

        validateUpdateTime(now);

        if (displayName.equals(newDisplayName)) {
            return;
        }

        this.displayName = newDisplayName;
        this.updatedAt = now;
    }

    /**
     * 關聯系統帳號。
     */
    public void linkTo(
            LinkedUserId userId,
            Instant now
    ) {
        Objects.requireNonNull(
                userId,
                "Linked user ID must not be null."
        );

        validateUpdateTime(now);
        validateLinkedUser(userId);

        if (isLinked()) {
            throw new BorrowerDomainException(
                    "Borrower is already linked to a user."
            );
        }

        this.userId = userId;
        this.updatedAt = now;
    }

    public boolean isLinked() {
        return userId != null;
    }

    public boolean isOwnedBy(OwnerId ownerId) {
        return this.ownerId.equals(ownerId);
    }

    public boolean isLinkedTo(LinkedUserId userId) {
        return this.userId != null
                && this.userId.equals(userId);
    }

    private void validateLinkedUser(
            LinkedUserId userId
    ) {
        if (userId != null
                && ownerId.value() == userId.value()) {

            throw new BorrowerDomainException(
                    "Borrower must not be linked to the owner."
            );
        }
    }

    private void validateUpdateTime(Instant now) {
        Objects.requireNonNull(
                now,
                "Updated time must not be null."
        );

        if (now.isBefore(updatedAt)) {
            throw new BorrowerDomainException(
                    "Updated time must not be before "
                            + "the previous updated time."
            );
        }
    }

    public BorrowerId id() {
        return id;
    }

    public OwnerId ownerId() {
        return ownerId;
    }

    public Optional<LinkedUserId> userId() {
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
