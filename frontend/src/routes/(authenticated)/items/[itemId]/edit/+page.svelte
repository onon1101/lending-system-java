<script lang="ts">
  import BackLink from "$lib/shared/components/navigation/BackLink.svelte";
  import { page } from "$app/state";
  import ItemDetail from "$lib/features/items/components/ItemDetail.svelte";
  import { PageContainer } from "$lib/shared/components";
</script>

<svelte:head>
  <title>編輯物品 | Lending System</title>
</svelte:head>

<PageContainer>
  <BackLink href={`/items/${page.params.itemId}`} label="返回物品詳細頁" class="mb-4" />
  <ItemDetail itemId={page.params.itemId!} startEditing />
</PageContainer>
