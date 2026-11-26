package onon1101.lendingsystem.item.uploadImage;

public record ImageOutcome(
        int index, String imageId, Integer sortOrder, String imageUrl, String errorCode) {}
