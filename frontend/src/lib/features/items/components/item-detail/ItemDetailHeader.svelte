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
  const actionClass =
    "inline-flex size-11 items-center justify-center rounded-lg border border-white/15 text-slate-200 hover:bg-white/10 focus-visible:outline-2 focus-visible:outline-sky-400";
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
      <span class="text-xs text-slate-400">你的物品</span>
    {/if}
  </div>

  {#if !editing}
    <h1 class="break-words text-3xl font-bold tracking-tight">
      {item.name}
    </h1>

    <nav aria-label="物品操作" class="flex flex-wrap items-center gap-2.5">
      {#if canEdit}
        <button type="button" class={actionClass} aria-label="編輯物品" title="編輯物品" onclick={onedit}>
          <AppIcon name="edit" />
        </button>
        <ManualLoanLink {item} iconOnly fromDetail />
        <button
          type="button"
          class={actionClass}
          aria-label={coverLabel}
          title={coverLabel}
          onclick={oneditcover}
        >
          <AppIcon name={item.imageUrl ? "image" : "plus"} />
        </button>
      {:else if publicView && item.availability === "AVAILABLE"}
        <a
          href={`/public-items/${encodeURIComponent(item.itemId)}/borrow`}
          class="inline-block rounded-lg bg-sky-500 px-4 py-2 text-sm font-semibold text-slate-950 hover:bg-sky-400"
        >
          申請借閱
        </a>
      {/if}

      <ItemDetailShare itemId={item.itemId} />
      <a
        href={`/items/${encodeURIComponent(item.itemId)}/history${publicView ? "?from=public" : ""}`}
        class={actionClass}
        aria-label="借閱歷史"
        title="借閱歷史"
      >
        <AppIcon name="history" />
      </a>
    </nav>
  {/if}
</header>
