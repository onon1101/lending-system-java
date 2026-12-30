<script lang="ts">
  import PageHeader from "$lib/shared/components/layout/PageHeader.svelte";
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

<PageContainer>
  <PageHeader
    title="借閱管理"
    subtitle="追蹤借閱進度，查看預計借用與歸還日期。"
  >
    {#snippet actions()}
      <a href="/orders/manual" class="button button-primary">
        <AppIcon name="plus" size={18} />
        手動建立借閱
      </a>
    {/snippet}
  </PageHeader>

  <OrderFilters {page} />
  <OrderResults {page} />
</PageContainer>
