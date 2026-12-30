<script lang="ts">
  import { trackContentLoading } from "$lib/shared/components/layout/content-loading.svelte";
  let loading = $state(true);
  trackContentLoading(() => loading);
  import { onMount } from "svelte";
  import { listItems } from "$lib/features/items/api/list-items";
  import DashboardShortcut from "$lib/features/dashboard/components/DashboardShortcut.svelte";
  import { PageContainer } from "$lib/shared/components";
  import AppIcon from "$lib/features/dashboard/components/AppIcon.svelte";

  let hasItems = $state<boolean | null>(null);

  onMount(() => {
    const controller = new AbortController();

    void listItems(0, 1, controller.signal)
      .then((result) => {
        if (!controller.signal.aborted) {
          hasItems = result.items.length > 0;
        }
      })
      .catch(() => {
        // 未取得資料時，保留功能入口，不顯示空白狀態。
      })
      .finally(() => { if (!controller.signal.aborted) loading = false; });

    return () => controller.abort();
  });
</script>

<svelte:head>
  <title>總覽 | 物品借用系統</title>
</svelte:head>
{#snippet plusIcon()}
  <AppIcon name="plus" size={18} />
{/snippet}

{#snippet itemsIcon()}
  <AppIcon name="package" size={22} />
{/snippet}

{#snippet ordersIcon()}
  <AppIcon name="exchange" size={22} />
{/snippet}

<PageContainer>
  <header class="mb-6 flex items-center justify-between gap-4">
    <h1 class="text-[1.75rem]">總覽</h1>

    <a href="/items/create" class="button button-primary">
      {@render plusIcon()}
      建立物品
    </a>
  </header>

  <div class="space-y-6">
    {#if hasItems === false}
      <section class="panel" aria-labelledby="empty-items-title">
        <h2 id="empty-items-title" class="mb-6 text-xl">尚未建立物品</h2>

        <a href="/items/create" class="button button-primary">
          {@render plusIcon()}
          建立物品
        </a>
      </section>
    {/if}

    <nav aria-label="功能捷徑" class="grid gap-4 sm:grid-cols-2">
      <DashboardShortcut href="/items" label="個人物品" icon={itemsIcon} />

      <DashboardShortcut href="/orders" label="借閱管理" icon={ordersIcon} />
    </nav>

    <a
      href="/public-items"
      class="inline-flex min-h-11 items-center gap-3
        rounded-control text-sm"
    >
      瀏覽公開物品

      <svg
        width="20"
        height="20"
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        stroke-width="1.75"
        stroke-linecap="round"
        stroke-linejoin="round"
        aria-hidden="true"
      >
        <path d="M5 12h14m-6-6 6 6-6 6" />
      </svg>
    </a>
  </div>
</PageContainer>
