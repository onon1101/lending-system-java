<script lang="ts">
  import BackLink from "$lib/shared/components/navigation/BackLink.svelte";
  import { page } from "$app/state";
  import { ItemDetail } from "$lib/features/items";
  const itemId = $derived(page.params.itemId ?? "");
</script>

<svelte:head><title>物品資料 | Lending System</title></svelte:head>
<div class="w-full px-4 py-4 sm:px-6">
  <BackLink href="/items" label="返回個人物品" class="mb-4" />
  <ItemDetail {itemId} />
</div>
