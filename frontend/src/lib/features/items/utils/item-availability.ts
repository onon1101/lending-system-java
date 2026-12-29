import type {ItemAvailability} from '../types/item.types';

export function getAvailabilityLabel(
    availability: ItemAvailability,
    compact = false,
    ): string {
  switch (availability) {
    case 'AVAILABLE':
      return compact ? '可用' : '可借閱';
    case 'SOLD':
      return '已出售';
    case 'BORROWED':
      return '借閱中';
    case 'ARCHIVED':
      return '已封存';
    case 'UNAVAILABLE':
      return compact ? '不可用' : '目前不可借閱';
    default:
      return availability;
  }
}

export function getAvailabilityClass(availability: ItemAvailability): string {
  const classes: Record<string, string> = {
    AVAILABLE: "item-status-available",
    BORROWED: "item-status-borrowed",
    UNAVAILABLE: "item-status-unavailable",
    SOLD: "item-status-sold",
    ARCHIVED: "item-status-archived",
  };
  return `item-status ${classes[availability] ?? "item-status-archived"}`;
}
