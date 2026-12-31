package onon1101.lendingsystem.item.history;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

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
import org.springframework.web.bind.annotation.RestController;

import reactor.core.publisher.Mono;

@Tag(name = "item")
@RestController
@RequestMapping("/api/v1/items")
public class ItemLoanHistoryController {

    private final ItemLoanHistoryUseCase historyService;

    public ItemLoanHistoryController(
            ItemLoanHistoryUseCase historyService
    ) {
        this.historyService = historyService;
    }

    @Operation(summary = "查詢指定物品的借閱歷史")
    @PublicApi
    @GetMapping("/{itemId}/loan-history")
    public Mono<ResponseEntity<ApiResponse<ItemLoanHistoryResponse>>> list(
            @PathVariable("itemId") String itemId,
            @Valid @ModelAttribute PaginationRequest paginationRequest
    ) {

        var page = new PageSpec(paginationRequest.page(),
                paginationRequest.size());

        return historyService
                .list(itemId, page)
                .map(outcome -> outcome.match(
                        ItemLoanHistoryController::success,
                        ItemLoanHistoryController::notFound
                ));
    }


    private static ResponseEntity<ApiResponse<ItemLoanHistoryResponse>> success(
            ItemLoanHistoryResult result
    ) {
        return ResponseEntity.ok(
                ApiResponse.success(HttpStatus.OK,
                        ItemLoanHistoryResponse.from(result)));
    }

    private static ResponseEntity<ApiResponse<ItemLoanHistoryResponse>> notFound(
            String errorCode
    ) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.failure(HttpStatus.NOT_FOUND, errorCode));
    }
}
