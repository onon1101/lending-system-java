<script lang="ts">
  import AppIcon from "$lib/features/dashboard/components/AppIcon.svelte";
  import type { ItemDetail } from "$lib/features/items/types/item.types";
  import { canLend } from "../api/create-manual-loan";

  let { item }: { item: ItemDetail } = $props();
</script>

{#if canLend(item)}
  <a href={`/orders/manual?itemId=${encodeURIComponent(item.itemId)}`}
    aria-label={`手動出借 ${item.name}`} class="button button-secondary">
    <AppIcon name="exchange" size={17} />手動出借
  </a>
{/if}
