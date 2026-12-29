import { authenticatedRequest } from "$lib/infrastructure/http";
import { API_ROUTES } from "$lib/shared/constants/api-routes";
import type { ItemDetail } from "$lib/features/items/types/item.types";

export function canLend(item: ItemDetail) {
  return item.ownedByCurrentUser && ["AVAILABLE", "BORROWED"].includes(item.availability);
}

export type CreateManualLoanRequest = {
  itemId: string;
  borrowerId: string;
  borrowedAt: string | null;
  returnedAt: string | null;
  note: string;
};

export type CreateManualLoanResponse = {
  orderId: string;
  itemId: string;
  borrowerId: string;
  borrowerNameSnapshot: string;
  itemNameSnapshot: string;
  source: "manual";
  status: "borrowed" | "returned";
  borrowedAt: string;
  returnedAt: string | null;
  createdAt: string;
};

export function createManualLoan(body: CreateManualLoanRequest, key: string) {
  return authenticatedRequest<CreateManualLoanResponse, CreateManualLoanRequest>(
    API_ROUTES.orders.manual,
    { method: "POST", headers: { "Idempotency-Key": key }, body },
  );
}
