export type ItemAvailability = string;

export type PurchaseCurrency = "USD" | "JPY" | "TWD" | "CNY";

export type ItemDetails = {
  purchaseCurrency: PurchaseCurrency | null;
  purchasePrice: number | null;
  purchaseDate: string | null;
  quantity: number;
  isAdult: boolean;
  material: string | null;
  author: string | null;
  circle: string | null;
};

export type CreateItemRequest = ItemDetails & {
  name: string;
  description: string;
};
export type CreateItemResponse = { itemId: string };
export type UpdateItemRequest = CreateItemRequest & {
  itemId: string;
  availability?: "AVAILABLE" | "UNAVAILABLE" | null;
};
export type DeleteItemRequest = { itemId: string };

export type ItemMutationResponse = {
  itemId: string;
  name?: string;
  description?: string;
  updatedAt?: string;
  archivedAt?: string;
};

export type ItemDetail = Partial<ItemDetails> & {
  itemId: string;
  imageUrl?: string | null;
  ownerId: string;
  ownerUsername: string;
  name: string;
  description: string;
  availability: ItemAvailability;
  ownedByCurrentUser: boolean;
  canRequestBorrow: boolean;
  createdAt: string;
  updatedAt: string;
};

export type ListItemsResponse = {
  items: ItemDetail[];
  response: {
    page: number;
    size: number;
    hasNext: boolean;
  };
};
