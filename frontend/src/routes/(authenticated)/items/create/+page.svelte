<script lang="ts">
  import { page } from "$app/state";
  import { CreateItemForm } from "$lib/features/items";
  import { BackLink, PageContainer } from "$lib/shared/components";
  const fromManualLoan = $derived(page.url.searchParams.get("from") === "manual-loan");
</script>

<svelte:head><title>建立物品 | Lending System</title></svelte:head>
<PageContainer>
  <BackLink href={fromManualLoan ? "/orders/manual" : "/items"}
    label={fromManualLoan ? "返回手動建立借閱" : "返回個人物品"} />
  <h1 class="mt-4 mb-6 text-3xl font-bold">建立物品</h1>
  <CreateItemForm />
</PageContainer>
