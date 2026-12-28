<script lang="ts">
  import AppIcon from "$lib/features/dashboard/components/AppIcon.svelte";
  import type { ItemDetail } from "$lib/features/items/types/item.types";
  import { canLend } from "../api/create-manual-loan";

  let { item, iconOnly = false, fromDetail = false }: { item: ItemDetail; iconOnly?: boolean; fromDetail?: boolean } = $props();
</script>

{#if canLend(item)}
  <a href={`/orders/manual?itemId=${encodeURIComponent(item.itemId)}${fromDetail ? "&from=detail" : ""}`}
    aria-label={`手動出借 ${item.name}`} title={iconOnly ? "手動出借" : undefined}
    class={iconOnly
      ? "inline-flex size-11 items-center justify-center rounded-lg border border-white/15 text-slate-200 hover:bg-white/10 focus-visible:outline-2 focus-visible:outline-sky-400"
      : "button button-secondary"}>
    <AppIcon name="exchange" size={iconOnly ? 20 : 17} />
    {#if !iconOnly}手動出借{/if}
  </a>
{/if}
