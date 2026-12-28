package onon1101.lendingsystem.item.uploadCover;

import java.time.Instant;
import onon1101.lendingsystem.item.uploadCover.repository.UploadCoverReader;
import onon1101.lendingsystem.item.uploadCover.repository.UploadCoverWriter;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
public class ManageCoverService implements ManageCoverUseCase {
    private final UploadCoverReader reader;
    private final UploadCoverWriter writer;

    public ManageCoverService(UploadCoverReader reader, UploadCoverWriter writer) {
        this.reader = reader;
        this.writer = writer;
    }

    @Override
    public Mono<Cover> findOwnedItem(String itemId, long ownerId) {
        return reader.findOwnedItem(itemId, ownerId).map(cover -> new Cover(cover.objectKey()));
    }

    @Override
    public Mono<Boolean> replace(String itemId, long ownerId, String expected, String next, Instant at) {
        return writer.replace(itemId, ownerId, expected, next, at);
    }
}
