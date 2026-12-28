package onon1101.lendingsystem.order.domain;

/**
 * 借閱紀錄所引用的物品識別碼。
 */
@org.springframework.modulith.NamedInterface("contracts")
public record ItemId(long value) {

    public ItemId {
        if (value <= 0) {
            throw new IllegalArgumentException(
                    "Item ID must be positive."
            );
        }
    }

    public static ItemId of (long value) {
        return new ItemId(value);
    }
}
