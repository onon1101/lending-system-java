<script lang="ts">
  import { page } from '$app/state';
  import ItemDetail from '$lib/features/items/components/ItemDetail.svelte';

  const itemId = $derived(page.params.itemId ?? '');
</script>

<svelte:head>
  <title>公開物品資料 | Lending System</title>
</svelte:head>

<div class="space-y-6">
  <a href="/public-items" class="inline-block text-sm text-sky-400 hover:text-sky-300">返回公開物品</a>
  <ItemDetail {itemId} publicView />
</div>
