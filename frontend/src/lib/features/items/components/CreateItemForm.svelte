<script lang="ts">
  import { goto } from "$app/navigation";
  import { page } from "$app/state";
  import {
    ApiContractError,
    ApiError,
  } from "$lib/infrastructure/http/api-error";
  import {
    Alert,
    SubmitButton,
  } from "$lib/shared/components";
  import { createItem } from "../api/create-item";
  import { uploadCover } from "../api/upload-cover";
  import ItemBasicFields from "./ItemBasicFields.svelte";
  import ItemCoverPicker from "./ItemCoverPicker.svelte";
  import { getItemDraftState } from "../state/item-draft-state.svelte";
  import type { CreateItemRequest } from "../types/item.types";

  import ItemDetailsFields from "./ItemDetailsFields.svelte";
  import { readItemDetails } from "../utils/item-details-form";

  const draft = getItemDraftState();
  const fromManualLoan = $derived(
    page.url.searchParams.get("from") === "manual-loan",
  );

  let selectedFile = $state<File | null>(null);
  let uploadedFile = $state<File | null>(null);

  let isSubmitting = $state(false);
  let errorMessage = $state("");

  let pendingRequest: {
    body: CreateItemRequest;
    key: string;
  } | null = null;

  let createdItemId = $state<string | null>(null);


  const STEPS = [
    { id: "basic", label: "基本資料" },
    { id: "details", label: "物品細節（選填）" },
    { id: "review", label: "確認建立" },
  ] as const;

  type Step = (typeof STEPS)[number]["id"];

  let step = $state<Step>("basic");
  let formElement = $state<HTMLFormElement>();

  const fieldsDisabled = $derived(isSubmitting || createdItemId !== null);
  const cancelHref = $derived(fromManualLoan ? "/orders/manual" : "/items");
  const submitLabel = $derived(
    createdItemId
      ? selectedFile && selectedFile !== uploadedFile
        ? "重試上傳並繼續"
        : fromManualLoan ? "返回建立借閱" : "前往物品頁面"
      : "確認建立",
  );
  const reviewFields = $derived([
    ["物品名稱", draft.name],
    ["持有數量", draft.details.quantity],
    ["物品描述", draft.description],
    ["成人物品", draft.details.isAdult ? "是" : "否"],
    ["買取幣別", draft.details.purchaseCurrency],
    ["單件買取價格", draft.details.purchasePrice],
    ["購買時間", draft.details.purchaseDate],
    ["材質", draft.details.material],
    ["作者", draft.details.author],
    ["社團", draft.details.circle],
    ["物品封面", selectedFile?.name],
  ]);

  function validateDraft(): boolean {
    errorMessage = "";
    if (!formElement?.reportValidity()) return false;
    if (!draft.name.trim()) {
      errorMessage = "請輸入物品名稱。";
      return false;
    }
    try {
      readItemDetails(draft.details);
      return true;
    } catch (error) {
      errorMessage = error instanceof Error ? error.message : "請確認物品資訊。";
      return false;
    }
  }

  function advance(target: Step) {
    if (fieldsDisabled || !validateDraft()) return;
    step = target;
  }

  function goBack() {
    if (fieldsDisabled) return;
    errorMessage = "";
    step = step === "review" ? "details" : "basic";
  }

  function handleSubmit(event: SubmitEvent) {
    if (step === "review") return submit(event);
    event.preventDefault();
    advance(step === "basic" ? "details" : "review");
  }

  async function submit(event: SubmitEvent) {
    event.preventDefault();

    if (isSubmitting) return;

    errorMessage = "";

    let body: CreateItemRequest;
    try {
      body = {
        name: draft.name.trim(),
        description: draft.description.trim(),
        ...readItemDetails(draft.details),
      };
    } catch (error) {
      errorMessage = error instanceof Error ? error.message : "請確認物品資訊。";
      return;
    }

    if (!createdItemId && !body.name) {
      errorMessage = "請輸入物品名稱。";
      return;
    }

    isSubmitting = true;

    try {
      if (!createdItemId) {
        const sameRequest =
          pendingRequest !== null &&
          JSON.stringify(pendingRequest.body) === JSON.stringify(body);

        if (!sameRequest) {
          pendingRequest = {
            body,
            key: crypto.randomUUID(),
          };
        }
        const pending = pendingRequest!;
        const result = await createItem(pending.body, pending.key);

        createdItemId = result.itemId;
        pendingRequest = null;
      }

      if (selectedFile && selectedFile !== uploadedFile) {
        const fileToUpload = selectedFile;
        try {
          await uploadCover(createdItemId!, fileToUpload);
          uploadedFile = fileToUpload;
        } catch {
          errorMessage =
            "物品已建立，但封面上傳失敗。請重試，或取消選圖後繼續。";
          return;
        }
      }

      await goto(
        fromManualLoan
          ? `/orders/manual?itemId=${encodeURIComponent(createdItemId!)}`
          : `/items/${createdItemId}`,
      );
      draft.clear();
    } catch (error) {
      if (createdItemId) {
        errorMessage = "物品已建立，但頁面跳轉失敗。請再次按下按鈕重試跳轉。";
      } else if (error instanceof ApiError) {
        switch (error.errorCode) {
          case "Idempotency.RequestInProgress":
            errorMessage = "建立請求仍在處理中，請稍後重試。";
            break;

          case "Idempotency.KeyReusedWithDifferentRequest":
            errorMessage = "請求識別碼與先前內容不一致，請確認後再送出。";
            break;

          case "Item.InvalidRequest":
          case "validation.InvalidRequest":
          case "Validation.InvalidRequest":
            errorMessage = "請求資料驗證失敗，請確認物品資料。";
            break;

          default:
            errorMessage = `建立失敗（${error.errorCode ?? error.status}）`;
        }
      } else if (error instanceof ApiContractError) {
        errorMessage = "伺服器回應格式異常，請稍後重試。";
      } else {
        errorMessage = "請求未完成，請確認連線後重試。";
      }
    } finally {
      isSubmitting = false;
    }
  }
</script>

<nav aria-label="建立進度" class="mb-8">
  <ol class="flex items-center gap-3 sm:gap-5">
    {#each STEPS as item, index (item.id)}
      <li
        aria-current={step === item.id ? "step" : undefined}
        class="flex min-w-0 items-center gap-2 text-content-muted sm:gap-4"
        class:flex-1={index < STEPS.length - 1}
      >
        <span
          class="flex size-9 shrink-0 items-center justify-center rounded-full border border-border font-semibold"
          class:bg-brand={step === item.id}
          class:text-on-brand={step === item.id}
        >{index + 1}</span>
        <span class="text-xs sm:shrink-0 sm:text-base" class:text-link={step === item.id}>
          {item.label}
        </span>
        {#if index < STEPS.length - 1}
          <span aria-hidden="true" class="min-w-3 flex-1 border-t border-dashed border-content-muted/50"></span>
        {/if}
      </li>
    {/each}
  </ol>
</nav>

<form
  bind:this={formElement}
  onsubmit={handleSubmit}
  class="rounded-panel border border-border bg-surface p-5 sm:p-8"
>
  {#if errorMessage}
    <div class="mb-6"><Alert message={errorMessage} /></div>
  {/if}

  {#if step === "basic"}
    <h2 class="mb-7 text-xl font-bold">基本資料</h2>
    <div class="grid gap-8 lg:grid-cols-[minmax(0,2fr)_minmax(0,1fr)]">
      <ItemBasicFields
        bind:name={draft.name}
        bind:description={draft.description}
        bind:quantity={draft.details.quantity}
        bind:isAdult={draft.details.isAdult}
        disabled={fieldsDisabled}
      />
      <ItemCoverPicker
        bind:file={selectedFile}
        disabled={isSubmitting}
        isAdult={draft.details.isAdult}
        fullWidth
      />
    </div>
  {:else if step === "details"}
    <h2 class="mb-7 text-xl font-bold">物品細節</h2>
    <ItemDetailsFields
      bind:value={draft.details}
      idPrefix="create-item"
      disabled={fieldsDisabled}
      showBasicFields={false}
    />
  {:else}
    <h2 class="mb-7 text-xl font-bold">確認建立</h2>
    <dl class="grid gap-6 sm:grid-cols-2">
      {#each reviewFields as [label, value] (label)}
        <div class="min-w-0">
          <dt class="text-sm text-content-muted">{label}</dt>
          <dd class="mt-1 whitespace-pre-wrap break-words">{value || "未填寫"}</dd>
        </div>
      {/each}
    </dl>
    {#if createdItemId}
      <p role="status" class="mt-6 text-sm text-success">
        物品已建立，可重試封面上傳，或取消選圖後繼續。
      </p>
      <div class="mt-5 max-w-sm">
        <ItemCoverPicker
          bind:file={selectedFile}
          disabled={isSubmitting}
          isAdult={draft.details.isAdult}
        />
      </div>
    {/if}
  {/if}

  <footer class="mt-8 flex flex-wrap items-center justify-between gap-4 border-t border-border pt-6">
    {#if step === "basic"}
      <a href={cancelHref} class="text-content-muted hover:text-link">取消</a>
    {:else}
      <button type="button" class="button button-secondary" disabled={fieldsDisabled} onclick={goBack}>
        上一步
      </button>
    {/if}
    <div class="flex w-full flex-wrap gap-3 sm:w-auto">
      {#if step === "basic"}
        <button
          type="button"
          class="button button-secondary"
          disabled={fieldsDisabled}
          onclick={() => advance("review")}
        >略過細節，直接確認</button>
      {/if}
      {#if step === "review"}
        <SubmitButton {isSubmitting} label={submitLabel} />
      {:else}
        <button type="submit" class="button button-primary" disabled={fieldsDisabled}>下一步 →</button>
      {/if}
    </div>
  </footer>
</form>
