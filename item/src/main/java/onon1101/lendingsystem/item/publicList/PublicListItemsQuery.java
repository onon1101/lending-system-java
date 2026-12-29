package onon1101.lendingsystem.item.publicList;
import java.util.Objects;
import onon1101.lendingsystem.shared.pagination.PageSpec;
public record PublicListItemsQuery(PageSpec pagination, String username) {
    public PublicListItemsQuery {

        Objects.requireNonNull(pagination, "Pagination must not be null.");

        username = username == null || username.isBlank()
                    ? null
                    : username.strip();
    }

    public PublicListItemsQuery(PageSpec pagination) {
        this(pagination, null);
    }
}
