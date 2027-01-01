import { authenticatedRequest, authenticatedRequestVoid } from "$lib/infrastructure/http";
import { API_ROUTES } from "$lib/shared/constants/api-routes";

const routes = API_ROUTES.borrowers;

export type Borrower = {
  borrowerId: string;
  displayName: string;
  linked: boolean;
  createdAt: string;
  updatedAt: string;
};

type BorrowerList = {
  borrowers: Borrower[];
  page: number;
  size: number;
  hasNext: boolean;
};

export function listBorrowers(page: number, signal: AbortSignal) {
  const query = new URLSearchParams({ page: String(page), size: "10" });
  return authenticatedRequest<BorrowerList>(`${routes.list}?${query}`, { signal });
}

export function createBorrower(displayName: string, key: string) {
  return authenticatedRequest<{ borrowerId: string }, { displayName: string }>(routes.create, {
    method: "POST",
    headers: { "Idempotency-Key": key },
    body: { displayName },
  });
}

type UpdateBorrower = Pick<Borrower, "borrowerId" | "displayName">;

export function updateBorrower(body: UpdateBorrower, key: string) {
  return authenticatedRequest<UpdateBorrower, Pick<UpdateBorrower, "displayName">>(routes.update(body.borrowerId), {
    method: "PATCH",
    headers: { "Idempotency-Key": key },
    body: { displayName: body.displayName },
  });
}

export function linkBorrowerAccount(id: string, userId: string) {
  return authenticatedRequestVoid(routes.linkAccount(id), { method: "PUT", body: { userId } });
}
