package onon1101.lendingsystem.item.uploadImage;

import java.util.UUID;

public record ImageOutcome(
        int index, UUID imageId, Integer sortOrder, String imageUrl, String errorCode) {}
