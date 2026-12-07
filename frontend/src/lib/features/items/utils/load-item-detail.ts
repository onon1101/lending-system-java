// utils/load-item-detail.ts
import { ApiError } from "$lib/infrastructure/http";
import { getItem } from "../api/get-item";
import { getPublicItem } from "../api/get-public-item";

export function loadItemDetail(
    itemId: string,
    publicView: boolean,
    signal: AbortSignal
) {
    return publicView
    ?getPublicItem(itemId,signal)
    :getItem(itemId);
}

export function getItemDetailLoadError(
    error: unknown,
    publicView: boolean
) :string {
    if (publicView && error instanceof ApiError && error.status === 404) {
        return "此物品目前無法公開瀏覽。";
    }

    return "無法取得物品資料。";
}
