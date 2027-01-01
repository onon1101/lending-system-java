package onon1101.lendingsystem.item.update;

import com.fasterxml.jackson.annotation.JsonCreator;

/** 僅允許擁有者手動切換的物品可用性。 */
public enum UpdateItemAvailability {
    AVAILABLE,
    UNAVAILABLE;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static UpdateItemAvailability fromJson(Object value) {
        if (value == null) return null;
        if (value instanceof String text) return valueOf(text);
        throw new IllegalArgumentException("Availability must be AVAILABLE or UNAVAILABLE");
    }
}
