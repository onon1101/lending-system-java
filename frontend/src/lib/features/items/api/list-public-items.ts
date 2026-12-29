import { request } from '$lib/infrastructure/http';
import { API_ROUTES } from '$lib/shared/constants/api-routes';
import type { ListItemsResponse } from '../types/item.types';

export function listPublicItems(
  page = 0,
  size = 20,
  signal?: AbortSignal,
  username?: string,
): Promise<ListItemsResponse> {
  const query = new URLSearchParams({ page: String(page), size: String(size) });
  const normalizedUsername = username?.trim();
  if (normalizedUsername) query.set('username', normalizedUsername);
  return request<ListItemsResponse>(`${API_ROUTES.items.listPublic}?${query}`, { signal });
}
