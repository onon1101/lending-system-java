<script lang="ts">
  import { page } from "$app/state";
  import { PageContainer } from "$lib/shared/components";
  import ManualLoanForm from "$lib/features/orders/components/ManualLoanForm.svelte";
</script>

<svelte:head><title>手動建立借閱 | Lending System</title></svelte:head>

<PageContainer>
  <div class="mx-auto max-w-3xl">
    <a href="/orders?role=lender" class="inline-flex items-center gap-2 text-sm text-content-muted hover:text-link">
      <svg aria-hidden="true" width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
        <path d="M20 12H4m7-7-7 7 7 7" />
      </svg>
      返回借閱管理
    </a>
    <header class="mt-4 mb-6">
      <h1 class="text-2xl font-bold sm:text-3xl">手動建立借閱</h1>
      <p class="mt-2 text-sm text-content-muted">登記已借出的物品，也可以補登過去的借閱紀錄。</p>
    </header>
    {#key page.url.searchParams.get("itemId")}
      <ManualLoanForm initialId={page.url.searchParams.get("itemId")} />
    {/key}
  </div>
</PageContainer>
