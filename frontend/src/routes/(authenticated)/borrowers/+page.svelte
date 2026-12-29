<script lang="ts">
  import BackLink from "$lib/shared/components/navigation/BackLink.svelte";
  import {
    PageContainer,
    LoadingIndicator,
    EmptyState,
  } from "$lib/shared/components";
  import FormMessage from "$lib/shared/components/feedback/FormMessage.svelte";
  import Toast from "$lib/shared/components/feedback/Toast.svelte";
  import AppIcon from "$lib/features/dashboard/components/AppIcon.svelte";
  import BorrowerList from "$lib/features/borrowers/components/BorrowerList.svelte";
  import BorrowerModal from "$lib/features/borrowers/components/BorrowerModal.svelte";
  import { createBorrowersPage } from "$lib/features/borrowers/borrowers-page.svelte";
  import Pagination from "$lib/shared/components/navigation/Pagination.svelte";

  const page = createBorrowersPage();
  const result = $derived(page.result);
</script>

<svelte:head><title>借閱者管理 | Lending System</title></svelte:head>

<PageContainer>
  <BackLink href="/dashboard" label="返回總覽" class="mb-4" />
  <header class="mb-6 grid grid-cols-[1fr_auto] items-center gap-y-2">
    <h1 class="text-2xl font-bold sm:text-3xl">借閱者管理</h1>
    <button
      type="button"
      class="button button-primary sm:row-span-2"
      disabled={page.submitting}
      onclick={() => page.open({ type: "create" })}
    >
      <AppIcon name="plus" size={18} />新增借閱者
    </button>
    <p class="col-span-2 text-sm text-content-muted sm:col-span-1">
      管理你的借閱者名單與帳號關聯。
    </p>
  </header>

  <section
    aria-label="借閱者名單"
    aria-busy={page.loading}
    class="overflow-hidden rounded-panel border border-border bg-surface shadow-panel"
  >
    {#if page.loading}
      <div class="grid min-h-64 place-items-center"><LoadingIndicator /></div>
    {:else if page.loadError}
      <div class="space-y-4 p-6 text-center">
        <FormMessage message={page.loadError} />
        <button
          type="button"
          class="button button-secondary"
          onclick={() => page.load()}
        >
          重新載入
        </button>
      </div>
    {:else if result}
      {#if result.borrowers.length}
        <BorrowerList borrowers={result.borrowers} onOpen={page.open} />
      {:else}
        <EmptyState message="尚無借閱者，請點選「新增借閱者」建立名單。" />
      {/if}
      {#if result.borrowers.length || result.page > 0}
        <footer class="border-t border-border px-4 pb-4 sm:px-6">
          <Pagination
            label="借閱者名單分頁"
            page={result.page}
            hasNext={result.hasNext}
            loading={page.loading}
            onPageChange={page.load}
          />
        </footer>
      {/if}
    {/if}
  </section>
</PageContainer>

{#if page.dialog}
  <BorrowerModal
    action={page.dialog}
    submitting={page.submitting}
    error={page.formError}
    onSubmit={page.submit}
    onClose={() => page.open(null)}
  />
{/if}
{#if page.success}
  <Toast
    type="success"
    message={page.success}
    onDismiss={page.dismissSuccess}
  />
{/if}
