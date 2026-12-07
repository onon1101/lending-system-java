import { authenticatedRequest } from "$lib/infrastructure/http";
import { API_ROUTES } from "$lib/shared/constants/api-routes";

type CreateOrderRequest = {
  itemId: string;
  plannedBorrowDate: string;
  plannedReturnDate: string;
};

type CreateOrderResponse = {
  orderId: string;
  status: string;
  plannedBorrowDate: string;
  plannedReturnDate: string;
};

export function createOrder(body: CreateOrderRequest) {
  return authenticatedRequest<CreateOrderResponse, CreateOrderRequest>(
    API_ROUTES.orders.create,
    { method: "POST", body },
  );
}
