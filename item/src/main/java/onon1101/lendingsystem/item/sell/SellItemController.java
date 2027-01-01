package onon1101.lendingsystem.item.sell;

import onon1101.lendingsystem.web.response.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
public class SellItemController {
    private final SellItemService service;

    public SellItemController(SellItemService service) {
        this.service = service;
    }

    @PostMapping("/api/v1/items/{itemId}/sell")
    public Mono<ResponseEntity<ApiResponse<Void>>> sell(@PathVariable("itemId") String itemId) {
        return service.sell(itemId)
                .map(
                        result ->
                                result.match(
                                        ignored ->
                                                ResponseEntity.ok(
                                                        ApiResponse.<Void>success(
                                                                HttpStatus.OK, null)),
                                        error ->
                                                ResponseEntity.status(HttpStatus.NOT_FOUND)
                                                        .body(
                                                                ApiResponse.<Void>failure(
                                                                        HttpStatus.NOT_FOUND,
                                                                        error))));
    }
}
