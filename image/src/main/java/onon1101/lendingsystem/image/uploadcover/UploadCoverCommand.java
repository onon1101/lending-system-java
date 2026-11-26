package onon1101.lendingsystem.image.uploadcover;

import reactor.core.publisher.Mono;

public record UploadCoverCommand(String itemId, Mono<ValidatedItemCover> image) {}
