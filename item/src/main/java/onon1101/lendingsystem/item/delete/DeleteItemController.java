package onon1101.lendingsystem.item.delete;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import onon1101.lendingsystem.web.response.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@Tag(name = "item", description = "物品相關 API")
@RestController
@RequestMapping("/api/v1/items")
public class DeleteItemController {

    private final DeleteItemUseCase deleteItemService;

    public DeleteItemController(DeleteItemUseCase deleteItemService) {
        this.deleteItemService = deleteItemService;
    }

    @Operation(summary = "刪除自己的物品")
    @DeleteMapping("/{itemId}")
    public Mono<ResponseEntity<ApiResponse<DeleteItemResponse>>> delete(
            @PathVariable("itemId") String itemId) {
        return deleteItemService
                .delete(new DeleteItemCommand(itemId))
                .map(
                        outcome ->
                                outcome.match(
                                        result ->
                                                ResponseEntity.ok(
                                                        ApiResponse.success(
                                                                HttpStatus.OK,
                                                                DeleteItemResponse.from(result))),
                                        errorCode ->
                                                ResponseEntity.status(HttpStatus.NOT_FOUND)
                                                        .body(
                                                                ApiResponse.failure(
                                                                        HttpStatus.NOT_FOUND,
                                                                        errorCode))));
    }
}
