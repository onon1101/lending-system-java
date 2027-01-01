package onon1101.lendingsystem.item.publicList;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import onon1101.lendingsystem.item.publicList.PublicListItemResponse.PublicItemResponse;
import onon1101.lendingsystem.shared.pagination.PageSpec;
import onon1101.lendingsystem.web.pagination.PaginationRequest;
import onon1101.lendingsystem.web.response.ApiResponse;
import onon1101.lendingsystem.web.security.PublicApi;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@Tag(name = "item", description = "物品相關 API")
@RestController
@RequestMapping("/api/v1/public/items")
public class PublicListItemController {
    private final PublicListItemUseCase publicListItemService;

    public PublicListItemController(PublicListItemUseCase publicListItemService) {
        this.publicListItemService = publicListItemService;
    }

    @Operation(summary = "公開查詢所有物品狀態")
    @GetMapping
    @PublicApi
    public Mono<ResponseEntity<ApiResponse<PublicListItemResponse>>> listPublic(
            @Valid @ModelAttribute PaginationRequest pagination,
            @RequestParam(required = false) String username) {

        var query =
                new PublicListItemsQuery(
                        new PageSpec(pagination.page(), pagination.size()), username);

        return publicListItemService
                .listPublic(query)
                .map(PublicListItemResponse::from)
                .map(PublicListItemController::successfulResponse);
    }

    @Operation(summary = "公開查詢指定物品")
    @GetMapping("/{itemId}")
    @PublicApi
    public Mono<ResponseEntity<ApiResponse<PublicItemResponse>>> retrievePublic(
            @PathVariable String itemId) {
        return publicListItemService
                .retrievePublic(itemId)
                .map(
                        preview ->
                                PublicItemResponse.fromPublicItem(
                                        preview.item(), preview.imageUrl()))
                .map(item -> ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, item)))
                .defaultIfEmpty(
                        ResponseEntity.status(HttpStatus.NOT_FOUND)
                                .body(
                                        ApiResponse.<PublicItemResponse>failure(
                                                HttpStatus.NOT_FOUND, "Item.NotFound")));
    }

    private static ResponseEntity<ApiResponse<PublicListItemResponse>> successfulResponse(
            PublicListItemResponse response) {
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, response));
    }
}
