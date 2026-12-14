<script lang="ts">
  import "$lib/features/orders/order-notice.css";
  import { PageContainer } from "$lib/shared/components";
  import OrderFilters from "$lib/features/orders/components/OrderFilters.svelte";
  import OrderResults from "$lib/features/orders/components/OrderResults.svelte";
  import { createOrdersPage } from "$lib/features/orders/orders-page.svelte";

  const page = createOrdersPage();
</script>

<svelte:head>
  <title>借閱管理 | Lending System</title>
</svelte:head>

<PageContainer>
  <header class="mb-6">
    <h1 class="text-2xl font-bold text-slate-100 sm:text-3xl">借閱管理</h1>
    <p class="mt-2 text-sm text-slate-300">
      追蹤借閱進度，查看預計借用與歸還日期。
    </p>
  </header>

  <OrderFilters {page} />
  <OrderResults {page} />
</PageContainer>
