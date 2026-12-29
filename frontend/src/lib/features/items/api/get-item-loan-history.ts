import { authenticatedRequest } from '$lib/infrastructure/http';
import { API_ROUTES } from '$lib/shared/constants/api-routes';

export type ItemLoanHistoryResponse = {
  purchaseDate?: string | null;
  soldAt?: string | null;
  entries: {
    orderId: string;
    borrowerUsername: string;
    status: string;
    borrowedAt: string | null;
    returnedAt: string | null;
  }[];
  pagination: { page: number; size: number; hasNext: boolean };
};

export function getItemLoanHistory(itemId: string, page = 0, signal?: AbortSignal) {
  const query = new URLSearchParams({ page: String(page), size: '10' });
  return authenticatedRequest<ItemLoanHistoryResponse>(
    `${API_ROUTES.items.loanHistory(itemId)}?${query}`,
    { signal },
  );
}
