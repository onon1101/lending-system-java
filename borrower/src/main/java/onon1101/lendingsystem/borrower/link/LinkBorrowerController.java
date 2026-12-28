package onon1101.lendingsystem.borrower.link;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import onon1101.lendingsystem.borrower.domain.BorrowerId;
import onon1101.lendingsystem.borrower.domain.LinkedUserId;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import onon1101.lendingsystem.web.response.ApiResponse;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1/borrowers")
public class LinkBorrowerController {
    private final LinkBorrowerService service;
    private final ExternalIdCodec ids;

    public LinkBorrowerController(LinkBorrowerService service, ExternalIdCodec ids) {
        this.service = service;
        this.ids = ids;
    }

    public record LinkRequest(@NotBlank String userId) {}

    @PutMapping("/{borrowerId}/account")
    public Mono<ResponseEntity<ApiResponse<Void>>> link(
            @PathVariable("borrowerId") String borrowerId, @Valid @RequestBody LinkRequest request) {
        return service.link(BorrowerId.of(ids.decode(Resource.BORROWER, borrowerId)),
                        LinkedUserId.of(ids.decode(Resource.USER, request.userId())))
                .onErrorReturn(DuplicateKeyException.class, LinkBorrowerService.Outcome.CONFLICT)
                .map(outcome -> switch (outcome) {
                    case LINKED -> ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, null));
                    case SELF -> ResponseEntity.badRequest().body(
                            ApiResponse.failure(HttpStatus.BAD_REQUEST, "Borrower.SelfLink"));
                    case CONFLICT -> ResponseEntity.status(HttpStatus.CONFLICT).body(
                            ApiResponse.failure(HttpStatus.CONFLICT, "Borrower.LinkConflict"));
                });
    }
}
