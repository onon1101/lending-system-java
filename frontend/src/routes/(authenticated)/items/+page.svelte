<script lang="ts">
  import Pagination from "$lib/shared/components/navigation/Pagination.svelte";
  import BackLink from "$lib/shared/components/navigation/BackLink.svelte";
  import { onMount } from "svelte";
  import { listItems } from "$lib/features/items";
  import type { ItemDetail } from "$lib/features/items/types/item.types";
  import ItemCard from "$lib/features/items/components/ItemCard.svelte";
  import {
    Alert,
    EmptyState,
    LoadingIndicator,
    PageContainer,
  } from "$lib/shared/components";
  import ViewSwitcher from "$lib/shared/components/navigation/ViewSwitcher.svelte";

  let view = $state<"list" | "grid">("grid");
  let items = $state<ItemDetail[]>([]);
  let currentPage = $state(0);
  let requestedPage = $state(0);
  let hasNext = $state(false);
  let loading = $state(true);
  let errorMessage = $state("");
  let controller: AbortController | undefined;

  async function loadItems(targetPage: number) {
    requestedPage = targetPage;
    controller?.abort();
    const requestController = new AbortController();
    controller = requestController;

    loading = true;
    errorMessage = "";

    try {
      const result = await listItems(targetPage, 20, requestController.signal);

      if (requestController.signal.aborted) return;

      items = result.items;
      currentPage = result.response.page;
      hasNext = result.response.hasNext;
    } catch {
      if (requestController.signal.aborted) return;

      errorMessage = "無法載入物品列表，請稍後重試。";
    } finally {
      if (controller === requestController) {
        loading = false;
      }
    }
  }

  onMount(() => {
    void loadItems(0);
    return () => controller?.abort();
  });
</script>

<svelte:head>
  <title>物品 | Lending System</title>
</svelte:head>

<PageContainer>
  <BackLink href="/dashboard" label="返回總覽" class="mb-4" />
  <div class="mb-6 flex flex-wrap items-center justify-between gap-4">
    <h1 class="text-3xl font-bold">物品</h1>

    <a href="/items/create" class="button button-primary">
      <svg
        width="18"
        height="18"
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        stroke-width="1.75"
        stroke-linecap="round"
        aria-hidden="true"
      >
        <path d="M12 5v14M5 12h14" />
      </svg>
      建立物品
    </a>
  </div>

  <div class="mb-3.5 flex justify-end">
    <ViewSwitcher value={view} onchange={(next) => (view = next)} />
  </div>

  <section aria-label="物品列表" aria-busy={loading}>
    {#if loading}
      <LoadingIndicator />
    {:else if errorMessage}
      <Alert message={errorMessage} />

      <button
        type="button"
        class="button button-secondary"
        onclick={() => loadItems(requestedPage)}
      >
        重新載入
      </button>
    {:else if items.length === 0}
      <EmptyState message="目前沒有可查看的物品。" />
    {:else}
      <div
        class={view === "grid"
          ? "grid items-start gap-4 sm:grid-cols-2 lg:grid-cols-3"
          : "overflow-hidden rounded-[15px] border border-border bg-surface"}
      >
        {#if view === "list"}
          <div
            class="hidden grid-cols-[1fr_2fr] gap-4 bg-surface-muted
        px-5 py-3 text-sm text-content-muted md:grid"
          >
            <span>物品名稱</span>
            <span>物品描述</span>
          </div>
        {/if}

        {#each items as item (item.itemId)}
          {#if view === "grid"}
            <ItemCard {item} />
          {:else}
            <a
              href={`/items/${encodeURIComponent(item.itemId)}`}
              class="grid gap-2 border-border px-5 py-4 text-sm
          text-content hover:bg-surface-hover hover:no-underline
          focus-visible:outline-2 focus-visible:outline-offset-[-2px]
          focus-visible:outline-link md:grid-cols-[1fr_2fr] md:gap-4"
              class:border-t={items[0].itemId !== item.itemId}
              class:md:border-t={true}
            >
              <strong class="wrap-anywhere text-base">{item.name}</strong>
              <span class="line-clamp-2 wrap-anywhere text-content-muted">
                {item.description || "尚未提供物品描述。"}
              </span>
            </a>
          {/if}
        {/each}
      </div>
    {/if}
  </section>

  <Pagination
    label="物品列表分頁"
    page={currentPage}
    {hasNext}
    {loading}
    onPageChange={loadItems}
  />
</PageContainer>
