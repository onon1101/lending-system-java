package onon1101.lendingsystem.infrastructure.image;

import reactor.core.publisher.Mono;

public interface ImageConverter {

    Mono<ValidatedImage> toSquareWebp(
            ValidatedImage image,
            int size,
            int quality);
}
