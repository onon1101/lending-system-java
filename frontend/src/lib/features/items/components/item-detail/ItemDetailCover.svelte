<script lang="ts">
  import type { ItemDetail } from "../../types/item.types";

  let { item }: { item: ItemDetail } = $props();
  let failedUrl = $state<string | null>(null);
</script>

<section aria-label="物品封面" class="relative min-w-0 lg:sticky lg:top-4">
  <div
    class="flex aspect-[4/3] w-full items-start justify-center lg:aspect-auto lg:h-[max(12rem,calc(100dvh-15rem))]"
  >
    <div
      class="relative flex max-h-full max-w-full items-center justify-center"
    >
      {#if item.imageUrl && failedUrl !== item.imageUrl}
        {@const imageUrl = item.imageUrl}
        <img
          src={imageUrl}
          alt={`${item.name}的封面`}
          class="block h-auto w-auto max-h-[70dvh] max-w-full object-contain lg:max-h-[max(12rem,calc(100dvh-15rem))]"
          onerror={() => {
            failedUrl = imageUrl;
          }}
        />
      {:else}
        <svg
          aria-label={item.imageUrl ? "封面無法顯示" : "尚未提供封面"}
          role="img"
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          stroke-width="1.5"
          class="h-16 w-16 text-slate-600"
        >
          <rect x="3" y="3" width="18" height="18" rx="3" />
          <circle cx="8.5" cy="8.5" r="1.5" />
          <path d="m3 17 5-5 4 4 4-6 5 7" />
        </svg>
      {/if}
    </div>
  </div>
</section>
