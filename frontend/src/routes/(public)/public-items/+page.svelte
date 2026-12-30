<script lang="ts">
  import { trackContentLoading } from "$lib/shared/components/layout/content-loading.svelte";
  import PageHeader from "$lib/shared/components/layout/PageHeader.svelte";
  import { page } from "$app/state";
  import { goto } from "$app/navigation";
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

  let usernameInput = $state("");
  const username = $derived(page.url.searchParams.get("username")?.trim() ?? "");

  async function loadItems(targetPage: number, selectedUsername = username) {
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
        selectedUsername,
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

  $effect(() => {
    const selectedUsername = username;
    usernameInput = selectedUsername;
    void loadItems(0, selectedUsername);
    return () => controller?.abort();
  });

  async function searchByUsername(event: SubmitEvent) {
    event.preventDefault();
    const url = new URL(page.url);
    const value = usernameInput.trim();
    if (value) url.searchParams.set("username", value);
    else url.searchParams.delete("username");
    await goto(`${url.pathname}${url.search}`, { keepFocus: true, noScroll: true });
  }
  trackContentLoading(() => loading);
</script>

<svelte:head>
  <title>公開物品 | Lending System</title>
</svelte:head>

<div class="space-y-6">
  <PageHeader
    title="公開物品"
    subtitle="依使用者名稱查詢，探索可借閱的公開物品。"
  />

  <form class="flex flex-wrap items-end gap-3" onsubmit={searchByUsername}>
    <label class="flex flex-col gap-2">
      <span class="text-sm text-content-muted">使用者名稱</span>
      <input
        type="search"
        name="username"
        bind:value={usernameInput}
        placeholder="輸入使用者名稱"
        class="rounded-lg border border-border bg-surface px-3 py-2 text-content"
      />
    </label>
    <button type="submit" class="button button-primary">查詢</button>
    {#if username}
      <a href="/public-items" class="button button-secondary">顯示全部</a>
    {/if}
  </form>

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
    onPageChange={(targetPage) => loadItems(targetPage)}
  />
</div>
