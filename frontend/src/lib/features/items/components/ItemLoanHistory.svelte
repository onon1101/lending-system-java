<script lang="ts">
  import { trackContentLoading } from "$lib/shared/components/layout/content-loading.svelte";
  import { onMount } from "svelte";
  import { Alert, LoadingIndicator } from "$lib/shared/components";
  import { formatDate } from "$lib/shared/utils/format-date";
  import {
    getItemLoanHistory,
    type ItemLoanHistoryResponse,
  } from "../api/get-item-loan-history";

  let { itemId }: { itemId: string } = $props();
  let entries = $state<ItemLoanHistoryResponse["entries"]>([]);
  let soldAt = $state<string | null>(null);
  let purchaseDate = $state<string | null>(null);
  type HistoryEvent = { key: string; at: string; text: string; kind: "borrowed" | "returned" | "sold" | "purchased" };
  const events = $derived.by(() => {
    const result: HistoryEvent[] = [];
    if (soldAt) result.push({ key: "sold", at: soldAt, text: "物品已出售", kind: "sold" });
    if (purchaseDate) result.push({ key: "purchased", at: purchaseDate, text: "購入物品", kind: "purchased" });
    for (const entry of entries) {
      if (entry.borrowedAt) result.push({ key: `${entry.orderId}-borrowed`, at: entry.borrowedAt, text: `出借給 ${entry.borrowerUsername}`, kind: "borrowed" });
      if (entry.returnedAt) result.push({ key: `${entry.orderId}-returned`, at: entry.returnedAt, text: `${entry.borrowerUsername} 已歸還`, kind: "returned" });
    }
    const time = (value: string) => new Date(value.length === 10 ? `${value}T00:00:00+08:00` : value).getTime();
    return result.sort((a, b) => time(b.at) - time(a.at));
  });
  let page = $state(0);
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
      soldAt = result.soldAt ?? null;
      purchaseDate = result.purchaseDate ?? null;
      const known = new Set(entries.map((entry) => entry.orderId));
      entries = [
        ...entries,
        ...result.entries.filter((entry) => !known.has(entry.orderId)),
      ];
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
    const observer = new IntersectionObserver(
      ([entry]) => {
        if (entry.isIntersecting) void loadNext();
      },
      { rootMargin: "200px" },
    );
    observer.observe(sentinel);
    return () => observer.disconnect();
  });
  trackContentLoading(() => page === 0 && !errorMessage);
</script>

{#snippet historyEvent(at: string, text: string, kind: "borrowed" | "returned" | "sold" | "purchased")}
  <li class="relative rounded-panel border border-border bg-surface p-4">
    <span
      aria-hidden="true"
      class={[
        "absolute -left-[33px] top-5 size-4 rounded-full",
        kind === "sold" ? "bg-red-600" : kind === "returned" ? "bg-success" : "bg-link",
      ]}
    ></span>
    <time datetime={at} class="text-sm text-content-muted">
      {kind === "purchased" ? at : formatDate(at)}
    </time>
    <p
      class={[
        "mt-1 wrap-anywhere",
        kind === "sold" ? "text-danger" : kind === "returned" ? "text-success" : "text-link",
      ]}
    >
      {text}
    </p>
  </li>
{/snippet}

<section
  aria-labelledby="loan-history-heading"
  class="mx-auto max-w-3xl space-y-6"
>
  <h1 id="loan-history-heading" class="text-2xl font-bold">借閱歷史</h1>
  {#if events.length}
    <ol class="ml-2 space-y-5 border-l-2 border-border pl-6">
      {#each events as event (event.key)}
        {@render historyEvent(event.at, event.text, event.kind)}
      {/each}
    </ol>
  {:else if !hasNext}
    <p class="text-content-muted">目前沒有借閱紀錄。</p>
  {/if}

  <div bind:this={sentinel} aria-live="polite">
    {#if errorMessage}
      <Alert message={errorMessage} />

      <button
        type="button"
        class="button button-secondary mt-2"
        onclick={loadNext}
      >
        重新載入
      </button>
    {:else if loading}
      <LoadingIndicator />
    {:else if !hasNext && events.length}
      <p class="text-center text-sm text-content-muted">已顯示全部紀錄</p>
    {/if}
  </div>
</section>
