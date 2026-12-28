import { onMount } from "svelte";
import { ApiError } from "$lib/infrastructure/http";
import {
  createBorrower, listBorrowers, updateBorrower, linkBorrowerAccount, type Borrower,
} from "./api/borrowers";

export type BorrowerDialog =
  | { type: "create" }
  | { type: "edit" | "link"; borrower: Borrower };

function errorMessage(error: unknown, fallback: string) {
  if (error instanceof ApiError) {
    switch (error.errorCode) {
      case "Borrower.SelfLink": return "無法關聯自己的帳號。";
      case "Borrower.LinkConflict": return "此帳號或借閱者已有其他關聯。";
      case "Borrower.NotFound": return "找不到借閱者，請重新整理名單。";
      case "Borrower.InvalidDisplayName": return "請輸入 1 至 100 個字元的名稱。";
      case "Idempotency.InvalidKey": return "操作識別碼無效，請重新開啟表單。";
    }
    if (error.status === 403) return "你沒有執行此操作的權限。";
  }
  return fallback;
}

export function createBorrowersPage() {
  let result = $state<Awaited<ReturnType<typeof listBorrowers>>>();
  let loading = $state(true);
  let loadError = $state("");
  let formError = $state("");
  let success = $state("");
  let dialog = $state<BorrowerDialog | null>(null);
  let submitting = $state(false);
  let requestedPage = 0;
  let controller: AbortController | undefined;
  let pending: { name: string; key: string } | undefined;

  onMount(() => {
    void load();
    return () => controller?.abort();
  });

  async function load(page = requestedPage) {
    controller?.abort();
    const request = new AbortController();
    controller = request;
    requestedPage = page;
    loading = true;
    loadError = "";
    try {
      const response = await listBorrowers(page, request.signal);
      if (!request.signal.aborted) result = response;
    } catch (error) {
      if (!request.signal.aborted) {
        loadError = errorMessage(error, "無法載入借閱者名單，請稍後再試。");
      }
    } finally {
      if (request === controller) loading = false;
    }
  }

  function open(value: BorrowerDialog | null) {
    if (submitting) return;
    pending = undefined;
    formError = "";
    success = "";
    dialog = value;
  }

  async function submit(input: string) {
    const action = dialog;
    const value = input.trim();
    if (!action || submitting || !value) return;
    submitting = true;
    formError = "";
    try {
      if (action.type === "link") {
        await linkBorrowerAccount(action.borrower.borrowerId, value);
        success = "已關聯帳號。";
      } else {
        // 同一表單重送相同名稱時沿用原操作識別碼。
        if (pending?.name !== value) pending = { name: value, key: crypto.randomUUID() };
        if (action.type === "create") {
          await createBorrower(value, pending.key);
          success = "已新增借閱者。";
        } else {
          await updateBorrower({
            borrowerId: action.borrower.borrowerId,
            displayName: value,
          }, pending.key);
          success = "已更新借閱者名稱。";
        }
      }
      dialog = null;
      pending = undefined;
      if (!controller?.signal.aborted) {
        await load(action.type === "create" ? 0 : result?.page);
      }
    } catch (error) {
      formError = errorMessage(error, action.type === "link"
        ? "關聯失敗，請確認使用者識別碼後再試。"
        : "儲存失敗，請稍後再試。");
    } finally {
      submitting = false;
    }
  }

  return {
    get result() { return result; },
    get loading() { return loading; },
    get loadError() { return loadError; },
    get formError() { return formError; },
    get success() { return success; },
    get submitting() { return submitting; },
    get dialog() { return dialog; },
    dismissSuccess() { success = ""; },
    load, open, submit,
  };
}
