<script lang="ts">
  import { onMount } from "svelte";
  import { Alert, LoadingIndicator } from "$lib/shared/components";
  import { formatDate } from "$lib/shared/utils/format-date";
  import { getItemLoanHistory, type ItemLoanHistoryResponse } from "../api/get-item-loan-history";

  let { itemId }: { itemId: string } = $props();
  let entries = $state<ItemLoanHistoryResponse["entries"]>([]);
  let page = 0;
  let hasNext = $state(true);
  let loading = $state(false);
  let errorMessage = $state("");
  let sentinel: HTMLDivElement;
  const controller = new AbortController();

  async function loadNext() {
    if (loading || !hasNext || controller.signal.aborted) return;
    loading = true;
    errorMessage = "";
    try {
      const result = await getItemLoanHistory(itemId, page, controller.signal);
      if (controller.signal.aborted) return;
      const known = new Set(entries.map((entry) => entry.orderId));
      entries = [...entries, ...result.entries.filter((entry) => !known.has(entry.orderId))];
      hasNext = result.pagination.hasNext;
      page += 1;
    } catch {
      if (!controller.signal.aborted) errorMessage = "無法取得借閱紀錄。";
    } finally {
      loading = false;
    }
  }

  onMount(() => {
    void loadNext();
    return () => controller.abort();
  });

  $effect(() => {
    if (loading || errorMessage || !hasNext || !sentinel) return;
    const observer = new IntersectionObserver(([entry]) => {
      if (entry.isIntersecting) void loadNext();
    }, { rootMargin: "200px" });
    observer.observe(sentinel);
    return () => observer.disconnect();
  });
</script>

<section aria-labelledby="loan-history-heading" class="mx-auto max-w-3xl space-y-6">
  <h1 id="loan-history-heading" class="text-2xl font-bold">借閱歷史</h1>
  {#if entries.length}
    <ol class="ml-2 space-y-5 border-l-2 border-white/15 pl-6">
      {#each entries as entry (entry.orderId)}
        {#if entry.returnedAt}
          <li class="relative rounded-xl border border-white/10 bg-white/5 p-4">
            <span class="absolute -left-[33px] top-5 size-4 rounded-full bg-emerald-400"></span>
            <time datetime={entry.returnedAt} class="text-sm text-slate-300">{formatDate(entry.returnedAt)}</time>
            <p class="mt-1 break-words text-emerald-300">{entry.borrowerUsername} 已歸還</p>
          </li>
        {/if}
        {#if entry.borrowedAt}
          <li class="relative rounded-xl border border-white/10 bg-white/5 p-4">
            <span class="absolute -left-[33px] top-5 size-4 rounded-full bg-sky-400"></span>
            <time datetime={entry.borrowedAt} class="text-sm text-slate-300">{formatDate(entry.borrowedAt)}</time>
            <p class="mt-1 break-words text-sky-300">出借給 {entry.borrowerUsername}</p>
          </li>
        {/if}
      {/each}
    </ol>
  {:else if !hasNext}
    <p class="text-slate-400">目前沒有借閱紀錄。</p>
  {/if}

  <div bind:this={sentinel} aria-live="polite">
    {#if errorMessage}
      <Alert message={errorMessage} />
      <button type="button" class="mt-2 text-sky-300" onclick={loadNext}>重新載入</button>
    {:else if loading}
      <LoadingIndicator />
    {:else if !hasNext && entries.length}
      <p class="text-center text-sm text-slate-400">已顯示全部紀錄</p>
    {/if}
  </div>
</section>
