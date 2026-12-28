<script lang="ts">
  import BackLink from "$lib/shared/components/navigation/BackLink.svelte";
  import { page } from "$app/state";
  import { PageContainer } from "$lib/shared/components";
  import ManualLoanForm from "$lib/features/orders/components/ManualLoanForm.svelte";

  const initialId = $derived(page.url.searchParams.get("itemId"));
  const fromDetail = $derived(!!initialId && page.url.searchParams.get("from") === "detail");
  const returnHref = $derived(fromDetail && initialId
    ? `/items/${encodeURIComponent(initialId)}`
    : "/orders?role=lender");
  const returnLabel = $derived(fromDetail ? "返回物品詳細資料" : "返回借閱管理");
</script>

<svelte:head><title>手動建立借閱 | Lending System</title></svelte:head>

<PageContainer>
  <div class="mx-auto max-w-3xl">
    <BackLink href={returnHref} label={returnLabel} />
    <header class="mt-4 mb-6">
      <h1 class="text-2xl font-bold sm:text-3xl">手動建立借閱</h1>
      <p class="mt-2 text-sm text-content-muted">登記已借出的物品，也可以補登過去的借閱紀錄。</p>
    </header>
    {#key initialId}
      <ManualLoanForm {initialId} {returnHref} {returnLabel} />
    {/key}
  </div>
</PageContainer>
