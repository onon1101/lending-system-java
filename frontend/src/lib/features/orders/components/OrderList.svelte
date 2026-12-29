<script lang="ts">
  import OrderActions from "./OrderActions.svelte";
  import { formatDate } from "$lib/shared/utils/format-date";
  import { getOrderPresentation, type OrderRow } from "../orders-page.svelte";

  let {
    orders,
    view,
    onUpdated,
  }: {
    orders: OrderRow[];
    view: "list" | "grid";
    onUpdated: (message: string) => void;
  } = $props();

  const columns = "md:grid-cols-[2fr_1fr_1.5fr_2.3fr_1fr] md:px-[23px]";

  function date(value: string | null) {
    return value?.replaceAll("-", "/") ?? "未指定";
  }
  function actualDate(value: string): string {
    const date = new Date(value);
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, "0");
    const day = String(date.getDate()).padStart(2, "0");
    return `${year}/${month}/${day}`;
  }
</script>

<div
  class={view === "grid"
    ? "grid items-start gap-4 sm:grid-cols-2 lg:grid-cols-3"
    : "overflow-hidden rounded-[15px] border border-border bg-surface"}
>
  {#if view === "list"}
    <div
      class="hidden gap-2.5 bg-surface-muted py-3 text-[13px] text-content-muted md:grid {columns}"
    >
      <span>物品名稱</span><span>方向</span><span>借閱對象</span>
      <span>借閱 → 歸還</span><span>狀態</span>
    </div>
  {/if}
  {#each orders as order (order.direction + order.orderId)}
    {@const display = getOrderPresentation(order, order.direction)}
    {@const outgoing = order.direction === "lender"}
    <details
      class={view === "grid"
        ? "overflow-hidden rounded-[15px] border border-border bg-surface"
        : "border-t border-border"}
    >
      <summary
        class="grid cursor-pointer items-center gap-2.5 px-4 py-4 text-sm wrap-anywhere
        hover:bg-surface-hover {view === 'list' ? columns : ''}"
      >
        <strong class="text-base">{order.itemName}</strong>
        <span
          class="justify-self-start rounded-lg bg-brand-soft px-2.5 py-1 text-[13px] font-semibold text-link"
        >
          {outgoing ? "↗ 借出" : "↙ 借入"}
        </span>
        <span>
          <small class="text-content-muted" class:md:hidden={view === "list"}>
            {display.counterpartyLabel}
          </small>{display.counterparty}
        </span>
        <span class="tabular-nums">
          {#if order.source === "manual"}
            <small class="text-content-muted">實際</small>
            {order.borrowedAt ? actualDate(order.borrowedAt) : "未指定"}
            →
            {order.returnedAt ? actualDate(order.returnedAt) : "尚未歸還"}
          {:else}
            <small class="text-content-muted" class:md:hidden={view === "list"}>
              預計
            </small>
            {date(order.plannedBorrowDate)} → {date(order.plannedReturnDate)}
          {/if}
        </span>
        <span
          class={[
            "justify-self-start rounded-full px-2.5 py-1 text-[13px] font-semibold",
            display.statusTone,
          ]}
        >
          {display.statusLabel}
        </span>
      </summary>
      <div class="px-5 py-4 text-sm">
        {#if display.pendingMessage}<p>{display.pendingMessage}</p>{/if}
        <dl
          class="mt-3 grid gap-3 border-t border-border pt-3 text-sm text-content sm:grid-cols-2"
        >
          <div>
            <dt class="text-content-muted">訂單編號</dt>
            <dd class="break-all">{order.orderId}</dd>
          </div>
          <div>
            <dt class="text-content-muted">
              {order.source === "manual" ? "手動借閱時間" : "申請時間"}
            </dt>
            <dd>
              {formatDate(
                order.requestedAt ?? order.borrowedAt ?? order.createdAt,
              )}
            </dd>
          </div>
          <div>
            <dt class="text-content-muted">借用人</dt>
            <dd class="break-words">
              {order.borrowerDisplayName ?? order.borrowerUsername}
            </dd>
          </div>
          <div>
            <dt class="text-content-muted">出借人</dt>
            <dd class="break-words">{order.lenderUsername}</dd>
          </div>
        </dl>

        <OrderActions
          orderId={order.orderId}
          itemName={order.itemName}
          role={order.direction}
          status={order.status}
          {onUpdated}
        />
      </div>
    </details>
  {/each}
</div>
