import type { ItemDetails } from "../types/item.types";

export function formatPurchasePrice(item: Partial<ItemDetails>): string {
  if (item.purchasePrice == null || !item.purchaseCurrency) return "未填寫";
  return new Intl.NumberFormat("zh-TW", {
    style: "currency",
    currency: item.purchaseCurrency,
    currencyDisplay: "code",
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(item.purchasePrice);
}
