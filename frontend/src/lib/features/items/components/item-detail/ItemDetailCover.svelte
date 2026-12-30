<script lang="ts">
  import AdultContentGuard from "../AdultContentGuard.svelte";
  import AppIcon from "$lib/features/dashboard/components/AppIcon.svelte";
  import type { ItemDetail } from "../../types/item.types";

  let { item }: { item: ItemDetail } = $props();
  let failedUrl = $state<string | null>(null);
</script>

<section aria-label="物品封面" class="relative min-w-0 lg:sticky lg:top-4">
  <div
    class="flex aspect-[4/3] w-full items-center justify-center
           lg:aspect-auto lg:h-[calc(100dvh-2rem)]"
  >
    <div
      class="relative flex max-h-full max-w-full items-center justify-center"
    >
      {#if item.imageUrl && failedUrl !== item.imageUrl}
        {@const imageUrl = item.imageUrl}
        <AdultContentGuard isAdult={item.isAdult}>
          <img
            src={imageUrl}
            alt={`${item.name}的封面`}
            class="block h-auto w-auto max-h-[70dvh] max-w-full object-contain
       lg:max-h-[calc(100dvh-2rem)]"
            onerror={() => {
              failedUrl = imageUrl;
            }}
          />
        </AdultContentGuard>
      {:else}
        <span
          role="img"
          aria-label={item.imageUrl ? "封面無法顯示" : "尚未提供封面"}
          class="inline-flex text-content-muted"
        >
          <AppIcon name="image" size={64} />
        </span>
      {/if}
    </div>
  </div>
</section>
