<script lang="ts">
  import OrderActions from "./OrderActions.svelte";
  import { formatDate } from '$lib/shared/utils/format-date';
  import type { OrderRole } from '../api/list-orders';
  import { getOrderPresentation, type Order } from '../orders-page.svelte';

  let { orders, role, onUpdated }: { orders: Order[]; role: OrderRole; onUpdated: (message: string) => void } = $props();
</script>

<ul class="divide-y divide-slate-700 rounded-xl border border-slate-700 bg-slate-900">
  {#each orders as order (order.orderId)}
    {@const display = getOrderPresentation(order, role)}
    <li class="p-4 sm:p-5">
      <div class="flex flex-wrap items-center gap-3">
        <h2 class="min-w-0 break-words font-semibold text-slate-100">{order.itemName}</h2>
        <span class="rounded-md px-2 py-0.5 text-xs font-medium {display.statusTone}">
          {display.statusLabel}
        </span>
      </div>

      <p class="mt-2 break-words text-sm text-slate-300">
        {display.counterpartyLabel}：{display.counterparty}
      </p>
      <p class="mt-1 text-sm text-slate-300">
        預計借閱期間：
        <span class="tabular-nums">{order.plannedBorrowDate ?? '未指定'}</span>
        至
        <span class="tabular-nums">{order.plannedReturnDate ?? '未指定'}</span>
      </p>

      {#if display.pendingMessage}
        <p class="mt-2 text-sm text-amber-200">{display.pendingMessage}</p>
      {/if}

      <details class="group mt-3">
        <summary class="min-h-11 w-fit cursor-pointer rounded-lg border border-slate-600
          px-3 py-2.5 text-sm text-slate-100 hover:bg-slate-800
          focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-blue-300">
          <span class="group-open:hidden">查看詳情</span>
          <span class="hidden group-open:inline">收合詳情</span>
        </summary>

        <dl class="mt-3 grid gap-3 border-t border-slate-700 pt-3 text-sm text-slate-100 sm:grid-cols-2">
          <div><dt class="text-slate-300">訂單編號</dt><dd class="break-all">{order.orderId}</dd></div>
          <div><dt class="text-slate-300">{order.source === 'manual' ? '手動借閱時間' : '申請時間'}</dt><dd>{formatDate(order.requestedAt ?? order.borrowedAt ?? order.createdAt)}</dd></div>
          <div><dt class="text-slate-300">借用人</dt><dd class="break-words">{order.borrowerDisplayName ?? order.borrowerUsername}</dd></div>
          <div><dt class="text-slate-300">出借人</dt><dd class="break-words">{order.lenderUsername}</dd></div>
        </dl>
      </details>
      <OrderActions orderId={order.orderId} itemName={order.itemName} {role} status={order.status} {onUpdated} />
    </li>
  {/each}
</ul>
