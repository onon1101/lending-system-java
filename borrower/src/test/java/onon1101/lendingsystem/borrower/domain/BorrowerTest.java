package onon1101.lendingsystem.borrower.domain;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BorrowerTest {
    private final BorrowerId id = BorrowerId.of(101);
    private final OwnerId owner = OwnerId.of(1);
    private final LinkedUserId user = LinkedUserId.of(2);
    private final BorrowerDisplayName name = BorrowerDisplayName.of("小明");
    private final BorrowerDisplayName alias = BorrowerDisplayName.of("同事小明");
    private final Instant start = Instant.parse("2026-01-01T00:00:00Z");
    private final Instant later = start.plusSeconds(60);
    private final Borrower borrower = Borrower.create(id, owner, name, start);
    private final Borrower linked = Borrower.createLinked(id, owner, user, name, start);

    @Test
    void shouldCreateUnlinked() {
        assertEquals(id, borrower.id());
        assertEquals(owner, borrower.ownerId());
        assertEquals(name, borrower.displayName());
        assertEquals(start, borrower.createdAt());
        assertEquals(start, borrower.updatedAt());
        assertTrue(borrower.userId().isEmpty());
        assertFalse(borrower.isLinked());
    }

    @Test
    void shouldCreateLinked() {
        assertTrue(linked.isLinked());
        assertTrue(linked.isLinkedTo(user));
        assertEquals(user, linked.userId().orElseThrow());
    }

    @Test
    void shouldRejectNullId() {
        assertThrows(NullPointerException.class,
                () -> Borrower.create(null, owner, name, start));
    }

    @Test
    void shouldRejectNullOwner() {
        assertThrows(NullPointerException.class,
                () -> Borrower.create(id, null, name, start));
    }

    @Test
    void shouldRejectNullName() {
        assertThrows(NullPointerException.class,
                () -> Borrower.create(id, owner, null, start));
    }

    @Test
    void shouldRejectNullLinkedUser() {
        assertThrows(NullPointerException.class,
                () -> Borrower.createLinked(id, owner, null, name, start));
    }

    @Test
    void shouldRejectSelfOnCreation() {
        assertThrows(BorrowerDomainException.class,
                () -> Borrower.createLinked(id, owner, LinkedUserId.of(owner.value()), name, start));
    }

    @Test
    void shouldRestoreLinked() {
        Borrower restored = Borrower.restore(id, owner, user, name, start, later);
        assertTrue(restored.isLinkedTo(user));
        assertEquals(start, restored.createdAt());
        assertEquals(later, restored.updatedAt());
        assertEquals(name, restored.displayName());
    }

    @Test
    void shouldRestoreUnlinked() {
        assertFalse(Borrower.restore(id, owner, null, name, start, later).isLinked());
    }

    @Test
    void shouldRejectInvalidTimes() {
        assertThrows(BorrowerDomainException.class,
                () -> Borrower.restore(id, owner, user, name, later, start));
    }

    @Test
    void shouldRename() {
        borrower.rename(alias, later);
        assertEquals(alias, borrower.displayName());
        assertEquals(start, borrower.createdAt());
        assertEquals(later, borrower.updatedAt());
    }

    @Test
    void shouldIgnoreUnchangedName() {
        borrower.rename(name, later);
        assertEquals(start, borrower.updatedAt());
    }

    @Test
    void shouldKeepLinkWhenRenaming() {
        linked.rename(alias, later);
        assertTrue(linked.isLinkedTo(user));
    }

    @Test
    void shouldRejectNullRename() {
        assertThrows(NullPointerException.class,
                () -> borrower.rename(null, later));
        assertEquals(name, borrower.displayName());
    }

    @Test
    void shouldRejectEarlyRename() {
        assertThrows(BorrowerDomainException.class,
                () -> borrower.rename(alias, start.minusSeconds(1)));
        assertEquals(name, borrower.displayName());
        assertEquals(start, borrower.updatedAt());
    }

    @Test
    void shouldLinkUser() {
        borrower.linkTo(user, later);
        assertTrue(borrower.isLinkedTo(user));
        assertEquals(later, borrower.updatedAt());
    }

    @Test
    void shouldKeepNameWhenLinking() {
        borrower.linkTo(user, later);
        assertEquals(name, borrower.displayName());
    }

    @Test
    void shouldRejectSelfLink() {
        assertThrows(BorrowerDomainException.class,
                () -> borrower.linkTo(LinkedUserId.of(owner.value()), later));
        assertFalse(borrower.isLinked());
        assertEquals(start, borrower.updatedAt());
    }

    @Test
    void shouldRejectChangingUser() {
        assertThrows(BorrowerDomainException.class,
                () -> linked.linkTo(LinkedUserId.of(3), later));
        assertTrue(linked.isLinkedTo(user));
        assertEquals(start, linked.updatedAt());
    }

    @Test
    void shouldRejectDuplicateLink() {
        assertThrows(BorrowerDomainException.class,
                () -> linked.linkTo(user, later));
    }

    @Test
    void shouldRejectEarlyLink() {
        assertThrows(BorrowerDomainException.class,
                () -> borrower.linkTo(user, start.minusSeconds(1)));
        assertFalse(borrower.isLinked());
    }

    @Test
    void shouldRejectUpdateBeforePreviousChange() {
        borrower.rename(alias, later);
        assertThrows(BorrowerDomainException.class,
                () -> borrower.linkTo(user, start));
        assertFalse(borrower.isLinked());
        assertEquals(later, borrower.updatedAt());
    }

    @Test
    void shouldRecognizeOwner() {
        assertTrue(borrower.isOwnedBy(OwnerId.of(1)));
    }

    @Test
    void shouldRejectOtherOwner() {
        assertFalse(borrower.isOwnedBy(OwnerId.of(user.value())));
    }

    @Test
    void shouldHaveNoLinkInitially() {
        assertFalse(borrower.isLinkedTo(user));
        assertFalse(borrower.isLinkedTo(null));
    }

    @Test
    void shouldRejectNullLinkWithoutChangingState() {
        assertThrows(NullPointerException.class, () -> borrower.linkTo(null, later));
        assertFalse(borrower.isLinked());
        assertEquals(start, borrower.updatedAt());
    }
}
