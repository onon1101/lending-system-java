import { goto } from "$app/navigation";
import { ApiError } from "$lib/infrastructure/http";
import { getItem } from "$lib/features/items/api/get-item";
import { listItems } from "$lib/features/items/api/list-items";
import type { ItemDetail } from "$lib/features/items/types/item.types";
import { createBorrower, listBorrowers, type Borrower } from "$lib/features/borrowers/api/borrowers";
import { canLend, createManualLoan } from "./api/create-manual-loan";

const messages: Record<string, string> = {
  "Order.Manual.ItemNotFound": "找不到物品，請重新選擇。",
  "Order.Manual.ItemUnavailable": "此物品目前無法出借。",
  "Order.Manual.BorrowerNotFound": "找不到借閱者，請重新選擇。",
  "Order.Manual.ActiveLoanExists": "此物品已有進行中的借閱紀錄。",
  "Order.Manual.HistoryOverlap": "借閱時間與既有紀錄重疊，請重新選擇時間。",
  "Order.Manual.BorrowedAtInFuture": "借閱時間不能晚於現在。",
  "Order.Manual.BorrowedAtRequired": "填寫歸還時間時，請同時指定借閱時間。",
  "Order.Manual.ReturnedAtInFuture": "歸還時間不能晚於現在。",
  "Order.Manual.ReturnedAtBeforeBorrowedAt": "歸還時間不能早於借閱時間。",
  "Order.Manual.NoteTooLong": "備註不能超過 2,000 個字元。",
  "Borrower.InvalidDisplayName": "請輸入有效的借閱者名稱。",
  "Idempotency.InvalidKey": "操作識別碼無效，請重新整理頁面。",
};

function explain(error: unknown, fallback: string) {
  if (!(error instanceof ApiError)) return fallback;
  if (error.status === 403) return "你沒有執行此操作的權限。";
  return messages[error.errorCode ?? ""] ?? fallback;
}

function localMinute() {
  const now = new Date();
  return new Date(now.getTime() - now.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
}

// 每個表單獨立保存最近一次請求，網路中斷後重送相同內容時沿用原鍵。
class Operation {
  private payload = "";
  private key = "";

  keyFor(value: unknown) {
    const payload = JSON.stringify(value);
    if (payload !== this.payload) {
      this.key = crypto.randomUUID();
      this.payload = payload;
    }
    return this.key;
  }
}

export class ManualLoanPage {
  items = $state<ItemDetail[]>([]);
  borrowers = $state<Pick<Borrower, "borrowerId" | "displayName" | "linked">[]>([]);
  itemId = $state("");
  borrowerId = $state("");
  borrowedAt = $state("");
  returnedAt = $state("");
  maxTime = $state("");
  note = $state("");
  loading = $state(true);
  loadError = $state("");
  error = $state("");
  submitting = $state(false);
  completed = $state(false);
  modal = $state(false);
  creating = $state(false);
  borrowerError = $state("");
  moreItems = $state(false);
  moreBorrowers = $state(false);
  fetching = $state(false);

  private itemPage = 0;
  private borrowerPage = 0;
  private controller = new AbortController();
  private loan = new Operation();
  private borrower = new Operation();

  selectedItem = $derived(this.items.find(i => i.itemId === this.itemId));
  selectedBorrower = $derived(this.borrowers.find(b => b.borrowerId === this.borrowerId));
  ready = $derived(!!this.selectedItem && !!this.selectedBorrower && !this.modal &&
    !this.loading && !this.submitting && !this.completed && this.note.length <= 2000);

  refreshMax() { this.maxTime = localMinute(); }

  setNow() {
    this.refreshMax();
    this.borrowedAt = this.maxTime;
  }

  destroy() { this.controller.abort(); }

  async initialize(initialId: string | null) {
    this.loading = true;
    this.loadError = this.error = "";
    this.items = [];
    this.borrowers = [];
    this.itemPage = this.borrowerPage = 0;
    try {
      const results = await Promise.allSettled([this.fetchItems(), this.fetchBorrowers()]);
      const failed = results.find(r => r.status === "rejected");
      if (failed) throw failed.reason;
      if (initialId && !this.controller.signal.aborted) {
        try {
          const item = this.items.find(i => i.itemId === initialId) ?? await getItem(initialId);
          if (canLend(item)) {
            if (!this.items.some(i => i.itemId === item.itemId)) this.items.unshift(item);
            this.itemId = item.itemId;
          } else {
            this.error = "指定的物品目前無法出借，請重新選擇。";
          }
        } catch {
          this.error = "無法取得指定的物品，請重新選擇。";
        }
      }
    } catch (error) {
      this.loadError = explain(error, "無法載入物品或借閱者名單，請重試。");
    } finally {
      this.loading = false;
    }
  }

  private async fetchItems() {
    const result = await listItems(this.itemPage, 20, this.controller.signal);
    const ids = new Set(this.items.map(i => i.itemId));
    this.items.push(...result.items.filter(i => canLend(i) && !ids.has(i.itemId)));
    this.itemPage = result.response.page + 1;
    this.moreItems = result.response.hasNext;
  }

  private async fetchBorrowers() {
    const result = await listBorrowers(this.borrowerPage, this.controller.signal);
    const ids = new Set(this.borrowers.map(b => b.borrowerId));
    this.borrowers.push(...result.borrowers.filter(b => !ids.has(b.borrowerId)));
    this.borrowerPage = result.page + 1;
    this.moreBorrowers = result.hasNext;
  }

  async more(kind: "item" | "borrower") {
    if (this.fetching) return;
    this.fetching = true;
    this.error = "";
    try {
      await (kind === "item" ? this.fetchItems() : this.fetchBorrowers());
    } catch (error) {
      this.error = explain(error, "無法載入更多資料，請重試。");
    } finally {
      this.fetching = false;
    }
  }

  openModal() {
    this.borrower = new Operation();
    this.borrowerError = "";
    this.modal = true;
  }

  async addBorrower(input: string) {
    const displayName = input.trim();
    if (!displayName || this.creating) return;
    this.creating = true;
    this.borrowerError = "";
    try {
      const { borrowerId } = await createBorrower(displayName, this.borrower.keyFor(displayName));
      this.borrowers = [
        { borrowerId, displayName, linked: false },
        ...this.borrowers.filter(b => b.borrowerId !== borrowerId),
      ];
      this.borrowerId = borrowerId;
      this.modal = false;
    } catch (error) {
      this.borrowerError = explain(error, "新增借閱者失敗，請重試。");
    } finally {
      this.creating = false;
    }
  }

  async submit(returnHref: string) {
    if (!this.ready) return;
    if (this.selectedItem?.availability === "BORROWED" && !this.returnedAt) {
      this.error = "此物品借閱中，僅能補登已歸還的歷史，請填寫借閱與歸還時間。";
      return;
    }
    const time = this.borrowedAt ? new Date(this.borrowedAt) : null;
    if (time && (!Number.isFinite(time.getTime()) || time.getTime() > Date.now())) {
      this.error = "請輸入不晚於現在的有效借閱時間。";
      return;
    }
    const returnedTime = this.returnedAt ? new Date(this.returnedAt) : null;
    if (returnedTime && !time) {
      this.error = "填寫歸還時間時，請同時指定借閱時間。";
      return;
    }
    if (returnedTime && (!Number.isFinite(returnedTime.getTime()) || returnedTime.getTime() > Date.now())) {
      this.error = "請輸入不晚於現在的有效歸還時間。";
      return;
    }
    if (returnedTime && time && returnedTime.getTime() < time.getTime()) {
      this.error = "歸還時間不能早於借閱時間。";
      return;
    }
    const body = {
      itemId: this.itemId, borrowerId: this.borrowerId,
      borrowedAt: time?.toISOString() ?? null,
      returnedAt: returnedTime?.toISOString() ?? null,
      note: this.note.trim(),
    };
    this.error = "";
    this.submitting = true;
    try {
      await createManualLoan(body, this.loan.keyFor(body));
      this.completed = true;
    } catch (error) {
      this.error = explain(error, "建立借閱紀錄失敗，請稍後重試。");
      return;
    } finally {
      this.submitting = false;
    }
    if (!this.controller.signal.aborted) {
      await goto(returnHref).catch(() => {
        this.error = "借閱已建立，請使用下方按鈕返回。";
      });
    }
  }
}
