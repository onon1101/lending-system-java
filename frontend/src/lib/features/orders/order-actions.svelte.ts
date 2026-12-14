import { changeOrderStatus, type OrderAction } from './api/change-order-status';
import type { OrderRole } from './api/list-orders';

export const actions = {
  approve: { label: '同意申請', confirm: '確認同意', description: '同意後，這筆申請會轉為已核准。', primary: true },
  reject: { label: '拒絕申請', confirm: '確認拒絕', description: '拒絕後，這筆申請將結束。', primary: false },
  borrow: { label: '確認借出', confirm: '確認借出', description: '請確認物品已交給借用人。', primary: true },
  return: { label: '確認歸還', confirm: '確認歸還', description: '請確認您已收到借用人歸還的物品。', primary: true },
  cancel: { label: '取消申請', confirm: '確認取消', description: '取消後，這筆申請將結束。', primary: false },
} as const;

export function getOrderActions(role: OrderRole, rawStatus: string): OrderAction[] {
  const status = rawStatus.toLowerCase();
  if (role === 'borrower') {
    return status === 'pending' || status === 'approved' ? ['cancel'] : [];
  }
  if (status === 'pending') return ['reject', 'approve'];
  if (status === 'approved') return ['borrow'];
  if (status === 'borrowed') return ['return'];
  return [];
}

export function actionTone(action: OrderAction) {
  return actions[action].primary
    ? 'border-blue-300 bg-blue-300 text-slate-950 hover:bg-blue-200'
    : 'border-rose-400/60 text-rose-200 hover:bg-rose-950';
}

type Context = {
  orderId: string;
  role: OrderRole;
  status: string;
  onUpdated: (message: string) => void;
};

export function createOrderActions(getContext: () => Context) {
  let selected = $state<OrderAction | null>(null);
  let busy = $state(false);
  let error = $state('');

  function pick(event: MouseEvent & { currentTarget: HTMLButtonElement }) {
    if (busy) return;
    const { role, status } = getContext();
    const next = getOrderActions(role, status).find(action => action === event.currentTarget.value);
    if (!next) return;
    error = '';
    selected = next;
  }

  function dismiss() {
    if (busy) return;
    selected = null;
    error = '';
  }

  function onDialogCancel(event: Event) {
    event.preventDefault();
    dismiss();
  }

  async function submit() {
    if (busy || !selected) return;
    const action = selected;
    const { orderId, role, status, onUpdated } = getContext();

    if (!getOrderActions(role, status).includes(action)) {
      error = '訂單狀態已變更，請重新載入後再試。';
      return;
    }

    error = '';
    busy = true;
    try {
      await changeOrderStatus(orderId, action);
      selected = null;
      onUpdated(`已完成「${actions[action].label}」。`);
    } catch {
      error = '無法更新訂單。請確認訂單狀態及操作權限，再試一次。';
    } finally {
      busy = false;
    }
  }

  return {
    get selected() { return selected; },
    get busy() { return busy; },
    get error() { return error; },
    pick,
    dismiss,
    onDialogCancel,
    submit,
  };
}

export function showOrderActionDialog(dialog: HTMLDialogElement) {
  dialog.showModal();
  return () => dialog.close();
}
