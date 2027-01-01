package onon1101.lendingsystem.item.update;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import onon1101.lendingsystem.web.response.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@Tag(name = "item", description = "物品相關 API")
@RestController
@RequestMapping("/api/v1/items")
public class UpdateItemController {

    private final UpdateItemUseCase updateItemService;

    public UpdateItemController(UpdateItemUseCase updateItemService) {
        this.updateItemService = updateItemService;
    }

    @Operation(summary = "更新自己的物品")
    @PutMapping("/{itemId}")
    public Mono<ResponseEntity<ApiResponse<UpdateItemResponse>>> update(
            @PathVariable("itemId") String itemId, @Valid @RequestBody UpdateItemRequest request) {
        return updateItemService
                .update(
                        new UpdateItemCommand(
                                itemId,
                                request.name(),
                                request.description(),
                                request.toDetails(),
                                request.availability()))
                .map(
                        outcome ->
                                outcome.match(
                                        result -> {
                                            UpdateItemResponse response =
                                                    new UpdateItemResponse(
                                                            result.itemId(),
                                                            result.name(),
                                                            result.description(),
                                                            result.updatedAt());

                                            return ResponseEntity.ok(
                                                    ApiResponse.success(HttpStatus.OK, response));
                                        },
                                        errorCode ->
                                                ResponseEntity.status(HttpStatus.NOT_FOUND)
                                                        .body(
                                                                ApiResponse.failure(
                                                                        HttpStatus.NOT_FOUND,
                                                                        errorCode))));
    }
}
