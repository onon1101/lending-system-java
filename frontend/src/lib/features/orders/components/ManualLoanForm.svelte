<script lang="ts">
  import { trackContentLoading } from "$lib/shared/components/layout/content-loading.svelte";
  import { onMount } from "svelte";
  import { goto } from "$app/navigation";
  import {
    FormInput,
    FormLabel,
    LoadingIndicator,
    SubmitButton,
  } from "$lib/shared/components";
  import FormMessage from "$lib/shared/components/feedback/FormMessage.svelte";
  import AppIcon from "$lib/features/dashboard/components/AppIcon.svelte";
  import BorrowerModal from "$lib/features/borrowers/components/BorrowerModal.svelte";
  import { ManualLoanPage } from "../manual-loan-page.svelte";
  import LoanSelect from "./LoanSelect.svelte";

  let {
    initialId,
    returnHref,
    returnLabel,
  }: {
    initialId: string | null;
    returnHref: string;
    returnLabel: string;
  } = $props();
  const page = new ManualLoanPage();
  const disabled = $derived(page.submitting || page.completed);
  const items = $derived(
    page.items.map((i) => ({ id: i.itemId, name: i.name })),
  );
  const borrowers = $derived(
    page.borrowers.map((b) => ({ id: b.borrowerId, name: b.displayName })),
  );

  onMount(() => {
    page.setNow();
    void page.initialize(initialId);
    const timer = window.setInterval(() => page.refreshMax(), 15000);
    return () => {
      window.clearInterval(timer);
      page.destroy();
    };
  });
  trackContentLoading(() => page.loading);
</script>

<section
  class="overflow-hidden rounded-panel border border-border bg-surface shadow-panel"
>
  {#if page.loading}
    <div class="grid min-h-64 place-items-center"><LoadingIndicator /></div>
  {:else if page.loadError}
    <div class="space-y-5 p-6 text-center">
      <FormMessage message={page.loadError} />
      <button
        type="button"
        class="button button-secondary"
        onclick={() => page.initialize(initialId)}
      >
        重新載入
      </button>
    </div>
  {:else}
    <form
      aria-busy={page.submitting}
      onsubmit={(event) => {
        event.preventDefault();
        void page.submit(returnHref);
      }}
    >
      <div class="space-y-5 p-4 sm:p-7">
        <LoanSelect
          id="loan-item"
          label="出借物品"
          options={items}
          bind:value={page.itemId}
          {disabled}
          badge="可出借"
          positive
          more={page.moreItems}
          fetching={page.fetching}
          onMore={() => page.more("item")}
        >
          <button
            type="button"
            {disabled}
            onclick={() => goto("/items/create?from=manual-loan")}
            class="inline-flex items-center gap-1 text-sm font-medium text-link hover:underline"
          >
            <AppIcon name="plus" size={16} />新增物品
          </button>
        </LoanSelect>

        <LoanSelect
          id="loan-borrower"
          label="借閱者"
          options={borrowers}
          bind:value={page.borrowerId}
          {disabled}
          badge={page.selectedBorrower?.linked ? "已關聯" : "未關聯"}
          positive={!!page.selectedBorrower?.linked}
          initial={Array.from(page.selectedBorrower?.displayName ?? "")[0]}
          more={page.moreBorrowers}
          fetching={page.fetching}
          onMore={() => page.more("borrower")}
        >
          <button
            type="button"
            {disabled}
            onclick={() => page.openModal()}
            class="inline-flex items-center gap-1 text-sm font-medium text-link hover:underline"
          >
            <AppIcon name="plus" size={16} />新增借閱者
          </button>
        </LoanSelect>

        {#if page.selectedItem?.availability === "BORROWED"}
          <p role="status" class="text-sm text-content-muted">
            此物品借閱中，可補登更早且已歸還的歷史。請填寫借閱及歸還時間，且不得與現有紀錄重疊。
          </p>
        {/if}
        <div>
          <div class="mb-2 flex items-center justify-between">
            <FormLabel for="loan-time" class="mb-0">借閱時間</FormLabel>
            <button
              type="button"
              {disabled}
              onclick={() => page.setNow()}
              class="inline-flex items-center gap-1 text-sm font-medium text-link hover:underline"
            >
              <AppIcon name="clock" size={17} />
              設為現在
            </button>
          </div>
          <FormInput
            id="loan-time"
            type="datetime-local"
            bind:value={page.borrowedAt}
            max={page.maxTime}
            {disabled}
            onfocus={() => page.refreshMax()}
            class="min-w-0"
          />
          <p class="mt-2 text-xs text-content-muted">
            留空則使用送出時的時間。
          </p>
        </div>

        <div>
          <div class="mb-2 flex items-center justify-between">
            <FormLabel for="loan-return-time" class="mb-0">歸還時間</FormLabel>
            <span class="text-xs text-content-muted">選填</span>
          </div>
          <FormInput
            id="loan-return-time"
            type="datetime-local"
            bind:value={page.returnedAt}
            min={page.borrowedAt || undefined}
            max={page.maxTime}
            {disabled}
            onfocus={() => page.refreshMax()}
            class="min-w-0"
          />
          <p class="mt-2 text-xs text-content-muted">
            留空表示尚未歸還；填寫時須指定借閱時間。
          </p>
        </div>

        <div>
          <div class="mb-2 flex items-center justify-between">
            <FormLabel for="loan-note" class="mb-0">備註</FormLabel>
            <span class="text-xs text-content-muted">選填</span>
          </div>
          <div class="relative">
            <textarea
              id="loan-note"
              bind:value={page.note}
              {disabled}
              maxlength="2000"
              rows="2"
              placeholder="例如：隨附配件、物品狀況"
              class="form-input min-h-24 resize-y pb-8"></textarea>
            <span
              class="pointer-events-none absolute right-4 bottom-2 text-xs text-content-muted"
            >
              {page.note.length} / 2000
            </span>
          </div>
        </div>

        <p
          class="flex items-start gap-2 rounded-control bg-brand-soft px-4 py-3 text-sm leading-6 text-link"
        >
          <span class="mt-0.5 inline-flex shrink-0">
            <AppIcon name="info" size={18} />
          </span>
          {page.returnedAt
            ? "建立後，借閱紀錄會標示為「已歸還」，無需借閱者確認。"
            : "建立後，物品會直接標示為「借閱中」，無需借閱者確認。"}
        </p>
        {#if page.completed}
          <p role="status" class="text-success">
            {page.error || "借閱紀錄已建立。"}
          </p>
        {:else if page.error}
          <FormMessage message={page.error} />
        {/if}
      </div>
      <footer class="flex justify-end gap-3 border-t border-border p-4 sm:px-7">
        {#if !page.submitting}
          <a
            href={returnHref}
            class="button button-secondary flex-1 sm:flex-none"
          >
            {page.completed ? returnLabel : "取消"}
          </a>
        {/if}
        {#if !page.completed}
          <div class="flex-1 sm:flex-none">
            <SubmitButton
              label="確認建立借閱"
              loadingLabel="建立中…"
              isSubmitting={page.submitting}
              disabled={!page.ready}
            />
          </div>
        {/if}
      </footer>
    </form>
  {/if}
</section>

{#if page.modal}
  <BorrowerModal
    action={{ type: "create" }}
    submitting={page.creating}
    error={page.borrowerError}
    onSubmit={(value) => page.addBorrower(value)}
    onClose={() => {
      if (!page.creating) page.modal = false;
    }}
  />
{/if}
