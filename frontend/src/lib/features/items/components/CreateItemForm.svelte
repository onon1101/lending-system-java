<script lang="ts">
  import { goto } from "$app/navigation";
  import { page } from "$app/state";
  import {
    ApiContractError,
    ApiError,
  } from "$lib/infrastructure/http/api-error";
  import {
    Alert,
    FormInput,
    FormLabel,
    SubmitButton,
  } from "$lib/shared/components";
  import { createItem } from "../api/create-item";
  import { uploadCover } from "../api/upload-cover";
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

{#if errorMessage}
  <Alert message={errorMessage} />
{/if}

<form class="max-w-xl space-y-5" onsubmit={submit}>
  <div>
    <FormLabel for="name" required={!createdItemId}>物品名稱</FormLabel><FormInput
      id="name"
      bind:value={draft.name}
      maxlength={100}
      required={!createdItemId}
      disabled={isSubmitting || createdItemId !== null}
    />
  </div>
  <div>
    <FormLabel for="description">物品描述</FormLabel><FormInput
      id="description"
      bind:value={draft.description}
      maxlength={2000}
      disabled={isSubmitting || createdItemId !== null}
    />
  </div>
  <ItemDetailsFields
    bind:value={draft.details}
    idPrefix="create-item"
    disabled={isSubmitting || createdItemId !== null}
  />
  <ItemCoverPicker bind:file={selectedFile} disabled={isSubmitting} isAdult={draft.details.isAdult} />

  {#if createdItemId}
    <p role="status" class="text-sm text-success">
      物品已建立，接下來可完成封面上傳。
    </p>
  {/if}

  <SubmitButton
    {isSubmitting}
    label={createdItemId
      ? selectedFile && selectedFile !== uploadedFile
        ? fromManualLoan
          ? "上傳封面並返回建立借閱"
          : "上傳封面並前往物品頁面"
        : fromManualLoan
          ? "返回建立借閱"
          : "前往物品頁面"
      : selectedFile
        ? "建立物品並上傳封面"
        : "建立物品"}
  />
</form>
