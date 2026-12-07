<script lang="ts">
  import { page } from "$app/state";
  import ItemDetail from "$lib/features/items/components/ItemDetail.svelte";
  import { PageContainer } from "$lib/shared/components";
</script>

<svelte:head>
  <title>編輯物品 | Lending System</title>
</svelte:head>

<PageContainer>
  <ItemDetail itemId={page.params.itemId!} startEditing />
</PageContainer>
