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
  return availability === 'AVAILABLE' ?
      'border-success/30 bg-success-soft text-success' :
      'border-border bg-surface-muted text-content-muted';
}
