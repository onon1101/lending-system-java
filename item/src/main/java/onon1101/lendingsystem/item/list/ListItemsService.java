package onon1101.lendingsystem.item.list;

import onon1101.lendingsystem.application.authorization.PermissionChecker;
import onon1101.lendingsystem.shared.pagination.Slice;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class ListItemsService implements ListItemsUseCase {

    private final ListItemsReader itemReader;
    private final PermissionChecker permissionChecker;
    private final ItemPreviewUrlReader previewUrlReader;

    public ListItemsService(
            ListItemsReader itemReader,
            PermissionChecker permissionChecker,
            ItemPreviewUrlReader previewUrlReader) {

        this.itemReader = itemReader;
        this.permissionChecker = permissionChecker;
        this.previewUrlReader = previewUrlReader;
    }

    @Override
    public Mono<ListItemsResult> list(ListItemsQuery query) {
        return permissionChecker
                .require("item:read")
                .flatMapMany(user -> itemReader.findVisibleItems(user.privateUserId(), query))
                .collectList()
                .map(items -> Slice.from(items, query.pagination()))
                .flatMap(slice -> resolvePreviews(slice, query));
    }

    private Mono<ListItemsResult> resolvePreviews(Slice<ListedItem> slice, ListItemsQuery query) {
        return Flux.fromIterable(slice.items())
                .concatMap(this::resolvePreview)
                .collectList()
                .map(
                        items ->
                                new ListItemsResult(
                                        items,
                                        query.pagination().page(),
                                        query.pagination().size(),
                                        slice.hasNext()));
    }

    private Mono<ListItemsResult.ItemPreview> resolvePreview(ListedItem item) {
        return previewUrlReader
                .resolve(item.coverObjectKey())
                .map(previewUrl -> new ListItemsResult.ItemPreview(item, previewUrl))
                .defaultIfEmpty(new ListItemsResult.ItemPreview(item, null));
    }
}
