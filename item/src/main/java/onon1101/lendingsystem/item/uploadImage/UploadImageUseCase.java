package onon1101.lendingsystem.item.uploadImage;

import onon1101.lendingsystem.shared.domain.Result;
import org.springframework.http.codec.multipart.Part;
import org.springframework.util.MultiValueMap;
import reactor.core.publisher.Mono;

public interface UploadImageUseCase {
    Mono<Result<UploadImageResponse>> uploadImage(
            String itemId, Mono<MultiValueMap<String, Part>> parts);
}
