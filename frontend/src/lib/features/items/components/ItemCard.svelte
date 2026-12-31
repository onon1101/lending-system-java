<script lang="ts">
  import AdultContentGuard from "./AdultContentGuard.svelte";
  import type { ItemDetail } from "../types/item.types";

  import {
    getAvailabilityClass,
    getAvailabilityLabel,
  } from "../utils/item-availability";
  import { formatPurchasePrice } from "../utils/format-purchase-price";

  let {
    item,
    publicListing = false,
  }: {
    item: ItemDetail;
    publicListing?: boolean;
  } = $props();

  let failedUrl = $state<string | null>(null);

  const availabilityLabels: Record<string, string> = {
    AVAILABLE: "開放借用",
    UNAVAILABLE: "暫停借用",
    BORROWED: "借閱中",
    SOLD: "已出售",
    ARCHIVED: "已封存",
  };
</script>

<article
  class="relative flex w-full min-w-0 flex-col overflow-hidden rounded-xl border border-border bg-surface text-content
    hover:bg-surface-hover hover:no-underline
    focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-link"
>
  <div
    class="flex aspect-[4/3] w-full shrink-0 items-center justify-center overflow-hidden bg-surface-muted"
  >
    {#if item.imageUrl && failedUrl !== item.imageUrl}
      {@const imageUrl = item.imageUrl}
      {#key imageUrl}
        <AdultContentGuard isAdult={item.isAdult} class="h-full w-full">
          <img
            src={imageUrl}
            alt={`${item.name}的封面`}
            class="h-full w-full object-contain"
            loading="lazy"
            decoding="async"
            onerror={() => (failedUrl = imageUrl)}
          />
        </AdultContentGuard>
      {/key}
    {:else}
      <span class="text-sm text-content-muted">
        {item.imageUrl ? "封面暫時無法顯示" : "尚未提供封面"}
      </span>
    {/if}
  </div>

  <a
    href={`${publicListing ? "/public-items" : "/items"}/${encodeURIComponent(item.itemId)}`}
    class="flex min-h-0 min-w-0 flex-1 flex-col overflow-hidden p-4 text-content hover:no-underline after:absolute after:inset-0 focus-visible:outline-2 focus-visible:outline-link"
  >
    <h2
      class="line-clamp-1 shrink-0 font-semibold leading-6 text-content"
      title={item.name}
    >
      {item.name}
    </h2>

    {#if publicListing}
      <div class="mt-2 flex h-6 min-w-0 shrink-0 items-center gap-3 text-sm">
        <span class="min-w-0 truncate text-content-muted">
          擁有者 {item.ownerUsername}
        </span>

        <span
          class={`w-fit rounded-full border px-2 py-0.5 text-xs ${getAvailabilityClass(item.availability)}`}
        >
          {availabilityLabels[item.availability] ?? "狀態未知"}
        </span>
      </div>
    {/if}

    {#if !publicListing}
      <dl class="mt-3 shrink-0 space-y-2 text-sm">
        <div class="grid grid-cols-[4.5rem_minmax(0,1fr)] items-center gap-x-3">
          <dt class="shrink-0 text-content-muted">物品狀態</dt>
          <dd
            class={`w-fit rounded-full border px-2 py-0.5 text-xs ${getAvailabilityClass(item.availability)}`}
          >
            {getAvailabilityLabel(item.availability, true)}
          </dd>
        </div>
        <div class="grid grid-cols-[4.5rem_minmax(0,1fr)] items-center gap-x-3">
          <dt class="shrink-0 text-content-muted">購買價格</dt>
          <dd class="min-w-0 truncate">{formatPurchasePrice(item)}</dd>
        </div>
        <div class="grid grid-cols-[4.5rem_minmax(0,1fr)] items-center gap-x-3">
          <dt class="shrink-0 text-content-muted">作者</dt>
          <dd class="min-w-0 truncate">{item.author || "未填寫"}</dd>
        </div>
      </dl>
    {/if}
  </a>
</article>
