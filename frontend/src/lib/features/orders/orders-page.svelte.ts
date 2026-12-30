import { trackContentLoading } from "$lib/shared/components/layout/content-loading.svelte";
import {listOrders, type ListOrdersResponse, type OrderRole, type OrderStatus} from './api/list-orders';

export type Order = ListOrdersResponse['orders'][number];
type StatusFilter = OrderStatus|'';

export type RoleFilter = OrderRole|'all';
export type OrderRow = Order;

export const roleOptions =
    [
      {value: 'all', label: '全部'},
      {value: 'borrower', label: '我的借入'},
      {value: 'lender', label: '我的借出'},
    ] as const


    export const statusLabels: Record<OrderStatus, string> = {
      pending: '待審核',
      approved: '已核准',
      borrowed: '借閱中',
      returned: '已歸還',
      rejected: '已拒絕',
      cancelled: '已取消',
    };

export const statusOptions = Object.entries(statusLabels);

const neutralStatusTone = 'bg-surface-muted text-content-muted';

const statusTones: Record<OrderStatus, string> = {
  pending: 'bg-warning-soft text-warning',
  approved: 'bg-success-soft text-success',
  borrowed: 'bg-brand-soft text-link',
  returned: 'bg-success-soft text-success',
  rejected: 'bg-danger-soft text-danger',
  cancelled: neutralStatusTone,
};

export const buttonClass =
    'inline-flex min-h-11 items-center justify-center rounded-lg border border-border ' +
    'px-4 py-2 text-sm font-medium text-content hover:bg-surface-hover disabled:opacity-40 ' +
    'focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brand';

export const emptyOrders = {
  borrower: {
    title: '還沒有借入訂單',
    description: '瀏覽公開物品，找到需要的物品後即可申請借閱。',
    href: '/public-items',
    actionLabel: '探索公開物品',
  },
  lender: {
    title: '還沒有借出訂單',
    description: '有人申請借用你的物品時，訂單會顯示在這裡。',
    href: '/items',
    actionLabel: '管理個人物品',
  },
} satisfies Record < OrderRole,
{
  title: string;
  description: string;
  href: string;
  actionLabel: string
}
> ;


export function getOrderPresentation(order: Order, role: OrderRole) {
  const status = order.status.toLowerCase() as OrderStatus;
  const isBorrower = role === 'borrower';

  return {
    statusLabel: Object.hasOwn(statusLabels, status) ? statusLabels[status] :
                                                       order.status,
    statusTone: Object.hasOwn(statusTones, status) ? statusTones[status] :
                                                     neutralStatusTone,
    counterpartyLabel: isBorrower ? '出借人' : '借用人',
    counterparty: isBorrower ?
        order.lenderUsername :
        order.borrowerDisplayName ?? order.borrowerUsername,
    pendingMessage: status === 'pending' ?
        (isBorrower ? '等待出借人審核' : '申請待審核') :
        '',
  };
}

export function createOrdersPage(initialRole: RoleFilter = 'all') {
  let role = $state<RoleFilter>(initialRole);
  let view = $state<'list'|'grid'>('list');
  let status = $state<StatusFilter>('');
  let pageIndex = $state(0);
  let reloadCount = $state(0);
  let result = $state<ListOrdersResponse|null>(null);
  let error = $state('');
  let actionNotice = $state('');
  trackContentLoading(() => !result && !error);

  $effect(() => {
    void reloadCount;
    const controller = new AbortController();

    result = null;
    error = '';

    void listOrders(role, status, pageIndex, controller.signal)
        .then((response) => {
          if (!controller.signal.aborted) result = response;
        })
        .catch(() => {
          if (!controller.signal.aborted) {
            error = '無法載入借閱訂單，請稍後重試。';
          }
        });

    return () => controller.abort();
  });

  function selectRole(nextRole: RoleFilter) {
    if (nextRole === role) return;

    actionNotice = '';
    role = nextRole;
    pageIndex = 0;
  }

  function selectStatus(nextStatus: string) {
    if (nextStatus !== '' && !Object.hasOwn(statusLabels, nextStatus)) return;

    actionNotice = '';
    status = nextStatus as StatusFilter;
    pageIndex = 0;
  }

  function onRoleChange(event: MouseEvent&{currentTarget: HTMLButtonElement}) {
    const value = event.currentTarget.value;
    if (value === 'all' || value === 'borrower' || value === 'lender')
      selectRole(value);
  }

  function onStatusChange(event: Event&{currentTarget: HTMLSelectElement}) {
    selectStatus(event.currentTarget.value);
  }

  function clearStatus() {
    selectStatus('');
  }

  function previousPage() {
    if (result && pageIndex > 0) pageIndex -= 1;
  }

  function nextPage() {
    if (result?.pagination.hasNext) pageIndex += 1;
  }

  function retry() {
    reloadCount += 1;
  }

  function dismissActionNotice() {
    actionNotice = '';
  }

  function refreshAfterAction(message: string) {
    actionNotice = message;
    retry();
  }

  return {
    get view() {
      return view;
    },
    setView(next: 'list'|'grid') {
      view = next;
    },
    get role() {
      return role;
    },
    get status() {
      return status;
    },
    get pageIndex() {
      return pageIndex;
    },
    get result() {
      return result;
    },
    get error() {
      return error;
    },
    get actionNotice() {
      return actionNotice;
    },
    refreshAfterAction,
    dismissActionNotice,
    onRoleChange,
    onStatusChange,
    clearStatus,
    previousPage,
    nextPage,
    retry,
  };
}

export type OrdersPage = ReturnType<typeof createOrdersPage>;
