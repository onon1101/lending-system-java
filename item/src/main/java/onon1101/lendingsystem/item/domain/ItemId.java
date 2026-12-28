package onon1101.lendingsystem.item.domain;

@org.springframework.modulith.NamedInterface("contracts")
public record ItemId(long value) {

    public ItemId {
        if (value <= 0) {
            throw new IllegalArgumentException("Item ID must be positive");
        }
    }

    public static ItemId of(long value) {
        return new ItemId(value);
    }
}
