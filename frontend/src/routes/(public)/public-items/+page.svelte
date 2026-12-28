<script lang="ts">
  import { onMount } from "svelte";
  import { listPublicItems } from "$lib/features/items/api/list-public-items";
  import type { ItemDetail } from "$lib/features/items/types/item.types";
  import ItemCard from "$lib/features/items/components/ItemCard.svelte";
  import { Alert, EmptyState, LoadingIndicator } from "$lib/shared/components";
  import Pagination from "$lib/shared/components/navigation/Pagination.svelte";

  let items = $state<ItemDetail[]>([]);
  let requestedPage = $state(0);
  let currentPage = $state(0);
  let hasNext = $state(false);
  let loading = $state(true);
  let errorMessage = $state("");
  let controller: AbortController | undefined;

  async function loadItems(targetPage: number) {
    controller?.abort();
    const requestController = new AbortController();
    controller = requestController;

    requestedPage = targetPage;
    loading = true;
    errorMessage = "";

    try {
      const result = await listPublicItems(
        targetPage,
        20,
        requestController.signal,
      );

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
  <title>公開物品 | Lending System</title>
</svelte:head>

<div class="space-y-6">
  <div class="mb-6 flex flex-wrap items-center justify-between gap-4">
    <h1 class="text-3xl font-bold">公開物品</h1>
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
      <EmptyState message="目前沒有公開的物品。" />
    {:else}
      <div class="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {#each items as item (item.itemId)}
          <ItemCard {item} publicListing />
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
</div>
