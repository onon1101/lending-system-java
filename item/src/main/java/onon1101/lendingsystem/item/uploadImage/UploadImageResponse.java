package onon1101.lendingsystem.item.uploadImage;

import java.util.List;
import java.util.UUID;

public record UploadImageResponse(UUID itemId, List<ImageOutcome> images) {}
