import type { ItemAvailability } from "../types/item.types";

export function getAvailabilityLabel(
  availability: ItemAvailability,
  compact = false,
): string {
  switch (availability) {
    case "AVAILABLE":
      return compact ? "可用" : "可借閱";
    case "UNAVAILABLE":
      return compact ? "不可用" : "目前不可借閱";
    default:
      return availability;
  }
}

export function getAvailabilityClass(
  availability: ItemAvailability,
): string {
  return availability === "AVAILABLE"
    ? "border-emerald-400/20 bg-emerald-400/10 text-emerald-300"
    : "border-slate-400/20 bg-slate-400/10 text-slate-300";
}
