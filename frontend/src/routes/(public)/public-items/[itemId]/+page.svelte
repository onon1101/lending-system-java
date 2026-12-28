<script lang="ts">
  import BackLink from "$lib/shared/components/navigation/BackLink.svelte";
  import { page } from '$app/state';
  import ItemDetail from '$lib/features/items/components/ItemDetail.svelte';

  const itemId = $derived(page.params.itemId ?? '');
</script>

<svelte:head>
  <title>公開物品資料 | Lending System</title>
</svelte:head>

<div class="space-y-6">
  <BackLink href="/public-items" label="返回公開物品" />
  <ItemDetail {itemId} publicView />
</div>
