package onon1101.lendingsystem.item.uploadCover;

public record UploadCoverResponse(String itemId, String imageUrl) {

    public static UploadCoverResponse from(UploadCoverResult result) {
        return new UploadCoverResponse(result.itemId(), result.imageUrl());
    }
}
