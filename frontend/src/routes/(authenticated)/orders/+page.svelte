<script lang="ts">
  import { listOrders, type ListOrdersResponse, type OrderRole, type OrderStatus } from '$lib/features/orders/api/list-orders';
  import { Alert, EmptyState, LoadingIndicator, PageContainer } from '$lib/shared/components';
  import { formatDate } from '$lib/shared/utils/format-date';

  let role = $state<OrderRole>('borrower');
  let status = $state<OrderStatus | ''>('');
  let currentPage = $state(0);
  let retry = $state(0);
  let result = $state<ListOrdersResponse | null>(null);
  let errorMessage = $state('');

  const statuses: Record<OrderStatus, string> = {
    pending: '待審核', approved: '已核准', borrowed: '借閱中',
    returned: '已歸還', rejected: '已拒絕', cancelled: '已取消',
  };

  $effect(() => {
    void retry;
    const controller = new AbortController();
    result = null;
    errorMessage = '';
    void listOrders(role, status, currentPage, controller.signal)
      .then((response) => {
        if (!controller.signal.aborted) result = response;
      })
      .catch(() => {
        if (!controller.signal.aborted) errorMessage = '無法載入借閱訂單，請稍後重試。';
      });
    return () => controller.abort();
  });
</script>

<svelte:head><title>借閱訂單 | Lending System</title></svelte:head>

<PageContainer>
  <h1 class="mb-6 text-3xl font-bold">借閱訂單</h1>
  <div class="mb-6 flex flex-wrap gap-4">
    <label class="space-x-2 text-sm">
      <span>訂單類型</span>
      <select class="rounded-lg border border-white/15 bg-slate-900 p-2" bind:value={role} onchange={() => (currentPage = 0)}>
        <option value="borrower">我的借入</option>
        <option value="lender">我的借出</option>
      </select>
    </label>
    <label class="space-x-2 text-sm">
      <span>狀態</span>
      <select class="rounded-lg border border-white/15 bg-slate-900 p-2" bind:value={status} onchange={() => (currentPage = 0)}>
        <option value="">全部狀態</option>
        {#each Object.entries(statuses) as [value, label]}
          <option {value}>{label}</option>
        {/each}
      </select>
    </label>
  </div>

  <section aria-label="借閱訂單列表" aria-busy={!result && !errorMessage}>
    {#if errorMessage}
      <Alert message={errorMessage} />
      <button type="button" class="mt-4 rounded-lg border border-white/15 px-4 py-2" onclick={() => (retry += 1)}>重新載入</button>
    {:else if !result}
      <LoadingIndicator />
    {:else if result.orders.length === 0}
      <EmptyState message="目前沒有符合條件的借閱訂單。" />
    {:else}
      <ul class="grid gap-4 md:grid-cols-2">
        {#each result.orders as order (order.orderId)}
          <li class="space-y-3 rounded-xl border border-white/10 bg-white/5 p-5">
            <h2 class="break-words text-lg font-semibold">{order.itemName}</h2>
            <p class="text-sm text-sky-300">{statuses[order.status.toLowerCase() as OrderStatus] ?? order.status}</p>
            <dl class="space-y-2 text-sm text-slate-300">
              <div><dt class="inline">借閱者：</dt><dd class="inline break-words">{order.borrowerUsername}</dd></div>
              <div><dt class="inline">出借者：</dt><dd class="inline break-words">{order.lenderUsername}</dd></div>
              <div><dt class="inline">預計借出：</dt><dd class="inline">{order.plannedBorrowDate ?? '未指定'}</dd></div>
              <div><dt class="inline">預計歸還：</dt><dd class="inline">{order.plannedReturnDate ?? '未指定'}</dd></div>
              <div><dt class="inline">申請時間：</dt><dd class="inline">{formatDate(order.requestedAt)}</dd></div>
            </dl>
          </li>
        {/each}
      </ul>
    {/if}
  </section>

  <nav aria-label="訂單分頁" class="mt-6 flex items-center justify-center gap-4">
    <button type="button" class="rounded-lg border border-white/15 px-4 py-2 disabled:opacity-40" disabled={!result || currentPage === 0} onclick={() => (currentPage -= 1)}>上一頁</button>
    <span class="text-sm text-slate-400" aria-live="polite">第 {currentPage + 1} 頁</span>
    <button type="button" class="rounded-lg border border-white/15 px-4 py-2 disabled:opacity-40" disabled={!result?.pagination.hasNext} onclick={() => (currentPage += 1)}>下一頁</button>
  </nav>
</PageContainer>
