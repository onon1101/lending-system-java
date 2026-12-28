import { authenticatedRequest } from '$lib/infrastructure/http';
import { API_ROUTES } from '$lib/shared/constants/api-routes';

export type OrderRole = 'borrower' | 'lender';
export type OrderStatus = 'pending' | 'approved' | 'borrowed' | 'returned' | 'rejected' | 'cancelled';

export type ListOrdersResponse = {
  orders: {
    orderId: string;
    itemId: string;
    itemName: string;
    borrowerId: string | null;
    borrowerRefId: string | null;
    borrowerDisplayName: string;
    source: 'request' | 'manual';
    borrowerUsername: string | null;
    lenderId: string;
    lenderUsername: string;
    status: string;
    plannedBorrowDate: string | null;
    plannedReturnDate: string | null;
    requestedAt: string | null;
    borrowedAt: string | null;
    returnedAt: string | null;
    createdAt: string;
  }[];
  pagination: { page: number; size: number; hasNext: boolean };
};

export function listOrders(
  role: OrderRole,
  status: OrderStatus | '',
  page = 0,
  signal?: AbortSignal,
): Promise<ListOrdersResponse> {
  const query = new URLSearchParams({ role, page: String(page), size: '20' });
  if (status) query.set('status', status);
  return authenticatedRequest<ListOrdersResponse>(`${API_ROUTES.orders.list}?${query}`, { signal });
}
