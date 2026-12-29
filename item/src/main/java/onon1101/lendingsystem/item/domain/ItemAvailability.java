package onon1101.lendingsystem.item.domain;

/** 物品狀態；借閱中時，資料庫另保留借出前的開放設定。 */
public enum ItemAvailability {
    AVAILABLE,
    UNAVAILABLE,
    BORROWED,
    SOLD,
    ARCHIVED;

    public boolean canReceiveBorrowRequest() {
        return this == AVAILABLE;
    }
}
