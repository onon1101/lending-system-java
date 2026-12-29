<script lang="ts">
  import AppIcon from "$lib/features/dashboard/components/AppIcon.svelte";
  import ManualLoanLink from "$lib/features/orders/components/ManualLoanLink.svelte";
  import type { ItemDetail } from "../../types/item.types";
  import {
    getAvailabilityClass,
    getAvailabilityLabel,
  } from "../../utils/item-availability";
  import ItemDetailShare from "./ItemDetailShare.svelte";

  let {
    item,
    publicView = false,
    editing = false,
    onedit,
    oneditcover,
  }: {
    item: ItemDetail;
    publicView?: boolean;
    editing?: boolean;
    onedit: () => void;
    oneditcover: () => void;
  } = $props();

  const canEdit = $derived(!publicView && item.ownedByCurrentUser);
  const coverLabel = $derived(item.imageUrl ? "更換圖片" : "新增圖片");
</script>

<header class="space-y-4">
  <div class="flex flex-wrap items-center gap-3">
    <span
      class={`rounded-full border px-3 py-1 text-xs font-medium ${getAvailabilityClass(
        item.availability,
      )}`}
    >
      {getAvailabilityLabel(item.availability)}
    </span>

    {#if item.ownedByCurrentUser}
      <span class="text-xs text-content-muted">你的物品</span>
    {/if}
  </div>

  {#if !editing}
    <h1 class="break-words text-3xl font-bold tracking-tight">
      {item.name}
    </h1>

    <nav aria-label="物品操作" class="grid grid-cols-2 gap-2.5">
      {#if canEdit}
        <ManualLoanLink {item} fromDetail />
        <button
          type="button"
          class="button button-secondary min-w-0 px-2"
          aria-label="編輯物品"
          title="編輯物品"
          onclick={onedit}
        >
          <AppIcon name="edit" size={18} />
          編輯物品
        </button>
        <button
          type="button"
          class="button button-secondary min-w-0 px-2"
          aria-label={coverLabel}
          title={coverLabel}
          onclick={oneditcover}
        >
          <AppIcon name="image" size={18} />
          {coverLabel}
        </button>
      {:else if publicView && item.availability === "AVAILABLE"}
        <a
          href={`/public-items/${encodeURIComponent(item.itemId)}/borrow`}
          class="button button-primary col-span-2"
        >
          申請借閱
        </a>
      {/if}

      <ItemDetailShare itemId={item.itemId} />
      <a
        href={`/items/${encodeURIComponent(item.itemId)}/history${publicView ? "?from=public" : ""}`}
        class="button button-secondary min-w-0 px-2"
        aria-label="借閱歷史"
        title="借閱歷史"
      >
        <AppIcon name="history" size={18} />
        借閱歷史
      </a>
    </nav>
  {/if}
</header>
