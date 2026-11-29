<script lang="ts">
  import { Alert, LoadingIndicator } from '$lib/shared/components';
  import { formatDate } from '$lib/shared/utils/format-date';
  import { getItemLoanHistory, type ItemLoanHistoryResponse } from '../api/get-item-loan-history';

  let { itemId }: { itemId: string } = $props();
  let page = $state(0);
  let history = $state<ItemLoanHistoryResponse | null>(null);
  let errorMessage = $state('');

  $effect(() => {
    const controller = new AbortController();
    history = null;
    errorMessage = '';

    void getItemLoanHistory(itemId, page, controller.signal)
      .then((result) => {
        if (!controller.signal.aborted) history = result;
      })
      .catch(() => {
        if (!controller.signal.aborted) errorMessage = '無法取得借閱紀錄。';
      });

    return () => controller.abort();
  });
</script>

<section aria-labelledby="loan-history-heading" class="space-y-4 border-t border-white/10 pt-6">
  <h2 id="loan-history-heading" class="text-lg font-semibold">借閱紀錄</h2>
  {#if errorMessage}
    <Alert message={errorMessage} />
    <button type="button" class="text-sm text-sky-400" onclick={() => (page = Math.max(0, page - 1))} disabled={page === 0}>上一頁</button>
  {:else if !history}
    <LoadingIndicator />
  {:else}
    {#if history.entries.length === 0}
      <p class="text-sm text-slate-400">目前沒有借閱紀錄。</p>
    {:else}
      <ul class="space-y-3">
        {#each history.entries as entry (entry.orderId)}
          <li class="space-y-1 rounded-xl border border-white/10 p-3 text-sm">
            <p class="break-words">借閱者：{entry.borrowerUsername}</p>
            <p class="text-slate-300">狀態：{entry.status}</p>
            <p class="text-slate-400">借出時間：{entry.borrowedAt ? formatDate(entry.borrowedAt) : '尚未借出'}</p>
            <p class="text-slate-400">歸還時間：{entry.returnedAt ? formatDate(entry.returnedAt) : '尚未歸還'}</p>
          </li>
        {/each}
      </ul>
    {/if}
    <nav aria-label="借閱紀錄分頁" class="flex items-center justify-between text-sm">
      <button type="button" class="text-sky-400 disabled:text-slate-600" disabled={page === 0} onclick={() => (page -= 1)}>上一頁</button>
      <span class="text-slate-400">第 {page + 1} 頁</span>
      <button type="button" class="text-sky-400 disabled:text-slate-600" disabled={!history.pagination.hasNext} onclick={() => (page += 1)}>下一頁</button>
    </nav>
  {/if}
</section>
