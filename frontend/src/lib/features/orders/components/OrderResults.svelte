<script lang="ts">
  import { overlay } from "$lib/shared/transitions/overlay";
  import { Alert, LoadingIndicator } from "$lib/shared/components";
  import {
    buttonClass,
    emptyOrders,
    type OrdersPage,
  } from "../orders-page.svelte";
  import OrderList from "./OrderList.svelte";

  import Pagination from "$lib/shared/components/navigation/Pagination.svelte";

  function changePage(targetPage: number) {
    if (targetPage === page.pageIndex - 1) page.previousPage();
    if (targetPage === page.pageIndex + 1) page.nextPage();
  }

  let { page }: { page: OrdersPage } = $props();
</script>

<div class="pointer-events-none fixed inset-x-4 top-4 z-50 flex justify-center">
  {#if page.actionNotice}
    <div
      transition:overlay={{ variant: "toast" }}
      class="overlay-toast pointer-events-auto flex w-full max-w-lg items-center
      justify-between gap-3 rounded-xl border border-success bg-surface px-4 py-3 shadow-xl"
    >
      <p role="status" class="text-sm text-success">{page.actionNotice}</p>
      <button
        type="button"
        class={buttonClass}
        onclick={page.dismissActionNotice}
      >
        關閉通知
      </button>
    </div>
  {/if}
</div>

<section aria-label="借閱訂單列表" aria-busy={!page.result && !page.error}>
  {#if page.error}
    <Alert message={page.error} />
    <button type="button" class="mt-4 {buttonClass}" onclick={page.retry}>
      重新載入
    </button>
  {:else if !page.result}
    <LoadingIndicator />
  {:else if page.result.orders.length === 0}
    <div
      class="rounded-xl border border-border bg-surface px-5 py-12 text-center"
    >
      {#if page.pageIndex > 0}
        <h2 class="text-lg font-semibold text-content">這一頁沒有訂單</h2>
        <p class="mt-2 text-sm text-content-muted">返回上一頁查看其他訂單。</p>
        <button
          type="button"
          class="mt-5 {buttonClass}"
          onclick={page.previousPage}
        >
          上一頁
        </button>
      {:else if page.status}
        <h2 class="text-lg font-semibold text-content">沒有符合條件的訂單</h2>
        <p class="mt-2 text-sm text-content-muted">
          切換狀態，或查看全部訂單。
        </p>
        <button
          type="button"
          class="mt-5 {buttonClass}"
          onclick={page.clearStatus}
        >
          清除篩選
        </button>
      {:else}
        {#if page.role === "all"}
          <h2 class="font-semibold">目前沒有借閱紀錄</h2>
        {:else}
          {@const empty = emptyOrders[page.role]}
          <h2 class="text-lg font-semibold text-content">{empty.title}</h2>
          <p class="mt-2 text-sm text-content-muted">{empty.description}</p>
          <a class="mt-5 {buttonClass}" href={empty.href}>
            {empty.actionLabel}
          </a>
        {/if}
      {/if}
    </div>
  {:else}
    <OrderList
      orders={page.result.orders}
      view={page.view}
      onUpdated={page.refreshAfterAction}
    />
    <p role="status" class="mt-4 text-sm text-content-muted">
      本頁 {page.result.orders.length} 筆訂單
    </p>

    {#if page.pageIndex > 0 || page.result.pagination.hasNext}
      <Pagination
        label="訂單分頁"
        page={page.pageIndex}
        hasNext={page.result.pagination.hasNext}
        loading={false}
        onPageChange={changePage}
      />
    {/if}
  {/if}
</section>
