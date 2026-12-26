package onon1101.lendingsystem.user.borrower.list;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import onon1101.lendingsystem.shared.pagination.PageSpec;
import onon1101.lendingsystem.web.pagination.PaginationRequest;
import onon1101.lendingsystem.web.response.ApiResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import reactor.core.publisher.Mono;

@Tag(name = "borrower", description = "借閱者管理 API")
@RestController
@RequestMapping("/api/v1/borrowers")
public class ListBorrowersController {

    private final ListBorrowersService service;

    public ListBorrowersController(ListBorrowersService service) {
        this.service = service;
    }

    @Operation(summary = "查詢自己的借閱者名單")
    @GetMapping
    public Mono<ResponseEntity<ApiResponse<ListBorrowersResponse>>> list(
            @Valid @ModelAttribute PaginationRequest pagination) {
        ListBorrowersQuery query = new ListBorrowersQuery(
                new PageSpec(pagination.page(), pagination.size()));

        return service
                .list(query)
                .map(ListBorrowersResponse::from)
                .map(response -> ResponseEntity.ok(
                        ApiResponse.success(HttpStatus.OK, response)));
    }
}
