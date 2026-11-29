import { request } from "$lib/infrastructure/http";
import { API_ROUTES } from "$lib/shared/constants/api-routes";
import type { ItemDetail } from "../types/item.types";

export function getPublicItem(
    itemId: string,
    signal?: AbortSignal
) :Promise<ItemDetail>{
    return request<ItemDetail>(
        API_ROUTES.items.retrievePublic(itemId),
        {
            signal
        }
    );
}
