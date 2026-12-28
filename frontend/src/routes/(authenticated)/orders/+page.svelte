<script lang="ts">
  import "$lib/features/orders/order-notice.css";
  import { PageContainer } from "$lib/shared/components";
  import OrderFilters from "$lib/features/orders/components/OrderFilters.svelte";
  import OrderResults from "$lib/features/orders/components/OrderResults.svelte";
  import { createOrdersPage } from "$lib/features/orders/orders-page.svelte";

  import { page as route } from "$app/state";
  import AppIcon from "$lib/features/dashboard/components/AppIcon.svelte";

  const page = createOrdersPage(
    route.url.searchParams.get("role") === "lender" ? "lender" : "borrower",
  );
</script>

<svelte:head>
  <title>借閱管理 | Lending System</title>
</svelte:head>

<PageContainer>
  <header class="mb-6">
    <div class="flex flex-wrap items-center justify-between gap-3">
      <h1 class="text-2xl font-bold text-content sm:text-3xl">借閱管理</h1>
      {#if page.role === "lender"}
        <a class="button button-primary" href="/orders/manual">
          <AppIcon name="plus" size={18} />手動建立借閱
        </a>
      {/if}
    </div>
    <p class="mt-2 text-sm text-content-muted">
      追蹤借閱進度，查看預計借用與歸還日期。
    </p>
  </header>

  <OrderFilters {page} />
  <OrderResults {page} />
</PageContainer>
