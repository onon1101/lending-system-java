<script lang="ts">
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
  }: {
    item: ItemDetail;
    publicView?: boolean;
    editing?: boolean;
    onedit: () => void;
  } = $props();

  const canEdit = $derived(!publicView && item.ownedByCurrentUser);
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

    {#if canEdit && !editing}
      <button
        type="button"
        onclick={onedit}
        class="ml-auto rounded-lg px-2 py-2 text-sm font-medium text-sky-300 hover:bg-white/5 focus-visible:outline-2 focus-visible:outline-sky-400"
      >
        編輯物品
      </button>
    {/if}
  </div>

  {#if !editing}
    <h1 class="break-words text-3xl font-bold tracking-tight">
      {item.name}
    </h1>

    {#if item.availability === "AVAILABLE"}
      {#if publicView}
        <a
          href={`/public-items/${encodeURIComponent(item.itemId)}/borrow`}
          class="inline-block rounded-lg bg-sky-500 px-4 py-2 text-sm font-semibold text-slate-950 hover:bg-sky-400"
        >
          申請借閱
        </a>
      {:else}
        <ManualLoanLink {item} />
        <ItemDetailShare itemId={item.itemId} />
      {/if}
    {/if}
  {/if}
</header>
