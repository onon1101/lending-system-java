<script lang="ts">
  import type { ItemDetail } from "../types/item.types";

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
    ARCHIVED: "已封存",
  };
</script>

<a
  href={`${publicListing ? "/public-items" : "/items"}/${encodeURIComponent(item.itemId)}`}
  class="block overflow-hidden rounded-xl border border-border bg-surface text-content
    hover:bg-surface-hover hover:no-underline
    focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-link"
>
  <div class="flex aspect-[4/3] items-center justify-center bg-surface-muted">
    {#if item.imageUrl && failedUrl !== item.imageUrl}
      {@const imageUrl = item.imageUrl}
      {#key imageUrl}
        <img
          src={imageUrl}
          alt={`${item.name}的封面`}
          class="h-full w-full object-contain"
          loading="lazy"
          decoding="async"
          onerror={() => (failedUrl = imageUrl)}
        />
      {/key}
    {:else}
      <span class="text-sm text-content-muted">
        {item.imageUrl ? "封面暫時無法顯示" : "尚未提供封面"}
      </span>
    {/if}
  </div>

  <div class="p-4">
    <h2 class="wrap-anywhere font-semibold text-content">{item.name}</h2>

    {#if publicListing}
      <div class="mt-2 flex flex-wrap items-center gap-x-3 gap-y-1 text-sm">
        <span class="wrap-anywhere text-content-muted">
          擁有者 {item.ownerUsername}
        </span>

        <span
          class={item.availability === "AVAILABLE"
            ? "text-success"
            : "text-content-muted"}
        >
          {availabilityLabels[item.availability] ?? "狀態未知"}
        </span>
      </div>
    {/if}

    <p class="mt-2 line-clamp-2 wrap-anywhere text-sm text-content-muted">
      {item.description}
    </p>
  </div>
</a>
