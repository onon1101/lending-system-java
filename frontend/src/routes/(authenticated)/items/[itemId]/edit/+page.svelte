<script lang="ts">
  import UpdateItemForm from "$lib/features/items/components/UpdateItemForm.svelte";
  import { PageContainer } from "$lib/shared/components";
</script>

<svelte:head>
  <title>編輯物品 | Lending System</title>
</svelte:head><PageContainer>
  <h1 class="mb-6 text-3xl font-bold">編輯物品</h1>
  <UpdateItemForm />
</PageContainer>
