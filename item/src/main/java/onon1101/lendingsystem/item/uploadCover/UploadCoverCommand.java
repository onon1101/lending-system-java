package onon1101.lendingsystem.item.uploadCover;

import onon1101.lendingsystem.infrastructure.image.ValidatedImage;
import reactor.core.publisher.Mono;

public record UploadCoverCommand(String itemId, Mono<ValidatedImage> image) {}
