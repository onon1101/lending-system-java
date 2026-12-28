<script lang="ts">
  import BackLink from "$lib/shared/components/navigation/BackLink.svelte";
  import { PageContainer } from "$lib/shared/components";
  import OrderFilters from "$lib/features/orders/components/OrderFilters.svelte";
  import OrderResults from "$lib/features/orders/components/OrderResults.svelte";
  import { createOrdersPage } from "$lib/features/orders/orders-page.svelte";

  import { page as route } from "$app/state";
  import AppIcon from "$lib/features/dashboard/components/AppIcon.svelte";

  const role = route.url.searchParams.get("role");
  const page = createOrdersPage(
    role === "lender" || role === "borrower" ? role : "all",
  );
</script>

<svelte:head>
  <title>借閱管理 | Lending System</title>
</svelte:head>

<div class="min-h-screen bg-page text-content">
<PageContainer>
  <div class="mx-auto max-w-[1050px]">
  <BackLink href="/dashboard" label="返回總覽" class="mb-4" />
  <header class="mb-5">
    <div class="flex flex-wrap items-center justify-between gap-3">
      <h1 class="text-2xl font-bold sm:text-[30px]">借閱管理</h1>
        <a class="button button-primary" href="/orders/manual">
          <AppIcon name="plus" size={18} />手動建立借閱
        </a>
    </div>
    <p class="mt-2 text-sm text-content-muted">
      追蹤借閱進度，查看預計借用與歸還日期。
    </p>
  </header>

  <OrderFilters {page} />
  <OrderResults {page} />
  </div>
</PageContainer>
</div>
