package onon1101.lendingsystem.order.manual;

public enum ManualLoanConflict {

    /**
     * 沒有借閱衝突。
     */
    NONE,

    /**
     * 物品已存在核准或借閱中的紀錄。
     */
    ACTIVE_LOAN,

    /**
     * 補登的借閱時間與歷史借閱紀錄重疊。
     */
    HISTORY_OVERLAP;

    public boolean exists() {
        return this != NONE;
    }

    public boolean isActiveLoan() {
        return this == ACTIVE_LOAN;
    }

    public boolean isHistoryOverlap() {
        return this == HISTORY_OVERLAP;
    }
}
