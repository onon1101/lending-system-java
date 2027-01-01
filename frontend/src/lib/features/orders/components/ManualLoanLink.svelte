<script lang="ts">
  import AppIcon from "$lib/features/dashboard/components/AppIcon.svelte";
  import type { ItemDetail } from "$lib/features/items/types/item.types";
  import { canLend } from "../api/create-manual-loan";

  let { item, iconOnly = false, fromDetail = false, menuItem = false, disabled = false }: { item: ItemDetail; iconOnly?: boolean; fromDetail?: boolean; menuItem?: boolean; disabled?: boolean } = $props();
</script>

{#if canLend(item)}
  <a href={`/orders/manual?itemId=${encodeURIComponent(item.itemId)}${fromDetail ? "&from=detail" : ""}`}
    aria-disabled={disabled || undefined}
    tabindex={disabled ? -1 : undefined}
    onclick={(event) => { if (disabled) event.preventDefault(); }}
    aria-label={`手動出借 ${item.name}`} title={iconOnly ? "手動出借" : undefined}
    class={menuItem
      ? "item-action"
      : iconOnly
      ? "icon-button"
      : fromDetail
        ? "button button-primary col-span-2 text-[15px] font-semibold"
        : "button button-secondary"}>
    <AppIcon name="exchange" size={iconOnly ? 20 : fromDetail ? 18 : 17} />
    {#if !iconOnly}手動出借{/if}
  </a>
{/if}
