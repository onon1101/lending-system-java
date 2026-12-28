<script lang="ts">
  import { page } from "$app/state";
  import BackLink from "$lib/shared/components/navigation/BackLink.svelte";
  import ItemLoanHistory from "$lib/features/items/components/ItemLoanHistory.svelte";

  const itemId = $derived(page.params.itemId ?? "");
  const detail = $derived(page.url.searchParams.get("from") === "public" ? "/public-items" : "/items");
</script>

<svelte:head><title>借閱歷史 | Lending System</title></svelte:head>

<div class="w-full px-4 py-4 sm:px-6">
  <BackLink href={`${detail}/${encodeURIComponent(itemId)}`} label="返回物品詳細資料" class="mb-4" />
  {#key itemId}
    <ItemLoanHistory {itemId} />
  {/key}
</div>
