package onon1101.lendingsystem.order.domain;

/**
 * 借閱紀錄建立當下的物品名稱快照。
 *
 * <p>物品日後更名時，不影響已保存的借閱歷史。</p>
 */
public record ItemNameSnapshot(
        String value
) {

    private static final int MAX_LENGTH = 100;

    public ItemNameSnapshot {
        if(value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Item name snapshot must not be blank."
            );
        }

        value = value.strip();

        if(value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException(
                    "Item name snapshot must not exceed "
                    + MAX_LENGTH
                    + " characters."
            );
        }
    }

    public static ItemNameSnapshot of(String value) {
        return new ItemNameSnapshot(value);
    }
}
