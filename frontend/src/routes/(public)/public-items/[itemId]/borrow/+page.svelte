<script lang="ts">
  import BackLink from "$lib/shared/components/navigation/BackLink.svelte";
  import { onMount } from "svelte";
  import { goto } from "$app/navigation";
  import { page } from "$app/state";
  import { createOrder } from "$lib/features/orders/api/create-order";
  import { getAccessToken } from "$lib/infrastructure/storage/token-storage";
  import { ApiError } from "$lib/infrastructure/http";
  import {
    Alert,
    FormInput,
    FormLabel,
    SubmitButton,
  } from "$lib/shared/components";

  let ready = $state(false);
  let submitting = $state(false);
  let plannedBorrowDate = $state("");
  let plannedReturnDate = $state("");
  let errorMessage = $state("");
  let submitted = $state(false);

  const messages: Record<string, string> = {
    "Order.InvalidDates": "借閱日期不得早於今天，歸還日期須晚於借閱日期。",
    "Order.CannotBorrowOwnItem": "無法借閱自己的物品。",
    "Order.ItemUnavailable": "此物品目前無法借閱。",
    "Order.OpenRequestExists": "你已有此物品的借閱申請。",
  };

  onMount(() => {
    if (!getAccessToken()) {
      void goto(`/login?borrowItem=${encodeURIComponent(page.params.itemId!)}`);
      return;
    }
    ready = true;
  });

  async function submit(event: SubmitEvent) {
    event.preventDefault();
    if (submitting || submitted) return;

    errorMessage = "";

    if (
      !plannedBorrowDate ||
      !plannedReturnDate ||
      plannedReturnDate <= plannedBorrowDate
    ) {
      errorMessage = "請選擇日期，歸還日期須晚於借閱日期。";
      return;
    }

    submitting = true;
    try {
      await createOrder({
        itemId: page.params.itemId!,
        plannedBorrowDate,
        plannedReturnDate,
      });
      submitted = true;
    } catch (error) {
      errorMessage =
        error instanceof ApiError
          ? (messages[error.errorCode ?? ""] ??
            (error.status === 404
              ? "找不到此物品。"
              : "無法送出申請，請稍後再試。"))
          : "無法送出申請，請稍後再試。";
    } finally {
      submitting = false;
    }
  }
</script>

<svelte:head>
  <title>申請借閱</title>
</svelte:head>

{#if ready}
  <section class="mx-auto max-w-lg space-y-6">
    <BackLink
      href={`/public-items/${page.params.itemId}`}
      label="返回物品詳細頁"
    />
    <h1 class="text-2xl font-bold">申請借閱</h1>

    {#if submitted}
      <p role="status" class="text-success">借閱申請已送出。</p>
      <a href="/orders">查看借閱紀錄</a>
    {:else}
      <form onsubmit={submit} class="space-y-4" aria-busy={submitting}>
        <div>
          <FormLabel for="planned-borrow-date">預計借閱日期</FormLabel>
          <FormInput
            id="planned-borrow-date"
            type="date"
            bind:value={plannedBorrowDate}
            required
            disabled={submitting}
          />
        </div>

        <div>
          <FormLabel for="planned-return-date">預計歸還日期</FormLabel>
          <FormInput
            id="planned-return-date"
            type="date"
            bind:value={plannedReturnDate}
            required
            disabled={submitting}
          />
        </div>

        {#if errorMessage}
          <Alert message={errorMessage} />
        {/if}

        <SubmitButton
          isSubmitting={submitting}
          label="送出借閱申請"
          loadingLabel="送出中…"
        />
      </form>
    {/if}
  </section>
{/if}
