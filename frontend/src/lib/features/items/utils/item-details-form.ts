import type { ItemDetails, PurchaseCurrency } from "../types/item.types";

export const PURCHASE_CURRENCIES = [
  { value: "USD", label: "美金 USD" },
  { value: "JPY", label: "日圓 JPY" },
  { value: "TWD", label: "台幣 TWD" },
  { value: "CNY", label: "人民幣 CNY" },
] as const;

export type ItemDetailsFormValue = {
  purchaseCurrency: PurchaseCurrency | "";
  purchasePrice: string;
  purchaseDate: string;
  quantity: string;
  isAdult: boolean;
  material: string;
  author: string;
  circle: string;
};

export function toItemDetailsForm(
  item: Partial<ItemDetails> = {},
): ItemDetailsFormValue {
  return {
    purchaseCurrency: item.purchaseCurrency ?? "",
    purchasePrice: item.purchasePrice?.toString() ?? "",
    purchaseDate: item.purchaseDate ?? "",
    quantity: String(item.quantity ?? 1),
    isAdult: item.isAdult ?? false,
    material: item.material ?? "",
    author: item.author ?? "",
    circle: item.circle ?? "",
  };
}

export function readItemDetails(value: ItemDetailsFormValue): ItemDetails {
  const price = value.purchasePrice.trim();
  const quantity = value.quantity.trim();

  if (Boolean(value.purchaseCurrency) !== Boolean(price)) {
    throw new Error("請同時填寫買取幣別與價格，或將兩者一起清空。");
  }

  if (value.purchaseCurrency && !PURCHASE_CURRENCIES.some(
    (currency) => currency.value === value.purchaseCurrency,
  )) {
    throw new Error("幣別只支援美金、日圓、台幣與人民幣。");
  }

  if (price && !/^\d{1,8}(?:\.\d{1,2})?$/.test(price)) {
    throw new Error("價格最多 8 位整數、2 位小數，且不得小於 0。");
  }

  if (!/^\d+$/.test(quantity) || Number(quantity) < 1 || Number(quantity) > 2147483647) {
    throw new Error("持有數量須為 1 至 2147483647 的整數。");
  }

  const text = (input: string) => input.trim() || null;
  if ([value.material, value.author, value.circle].some((input) => input.length > 255)) {
    throw new Error("材質、作者與社團各最多 255 字元。");
  }

  return {
    purchaseCurrency: value.purchaseCurrency || null,
    purchasePrice: price ? Number(price) : null,
    purchaseDate: value.purchaseDate || null,
    quantity: Number(quantity),
    isAdult: value.isAdult,
    material: text(value.material),
    author: text(value.author),
    circle: text(value.circle),
  };
}
