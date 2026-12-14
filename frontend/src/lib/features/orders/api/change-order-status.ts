import { authenticatedRequest } from '$lib/infrastructure/http';
import { API_ROUTES } from '$lib/shared/constants/api-routes';

export type OrderAction = 'approve' | 'reject' | 'borrow' | 'return' | 'cancel';

export function changeOrderStatus(orderId: string, action: OrderAction) {
  return authenticatedRequest<{ orderId: string; status: string }>(
    API_ROUTES.orders.action(orderId, action),
    { method: 'POST' },
  );
}
