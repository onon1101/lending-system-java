package onon1101.lendingsystem.item.uploadImage;

import java.util.List;

public record UploadImageResponse(String itemId, List<ImageOutcome> images) {}
