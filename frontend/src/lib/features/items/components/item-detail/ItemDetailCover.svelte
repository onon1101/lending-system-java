<script lang="ts">
  import { onDestroy } from "svelte";
  import { Alert } from "$lib/shared/components";
  import { uploadCover } from "../../api/upload-cover";
  import type { ItemDetail } from "../../types/item.types";
  import ItemCoverPicker from "../ItemCoverPicker.svelte";

  let {
    item = $bindable(),
    publicView = false,
  }: {
    item: ItemDetail;
    publicView?: boolean;
  } = $props();

  let failedUrl = $state<string | null>(null);
  let editing = $state(false);
  let selectedFile = $state<File | null>(null);
  let uploading = $state(false);
  let error = $state("");
  let status = $state("");
  let active = true;

  const canEdit = $derived(!publicView && item.ownedByCurrentUser);

  onDestroy(() => {
    active = false;
  });

  function startEdit() {
    editing = true;
    selectedFile = null;
    error = "";
    status = "";
  }

  function cancelEdit() {
    if (uploading) return;

    editing = false;
    selectedFile = null;
    error = "";
  }

  async function saveCover(event: SubmitEvent) {
    event.preventDefault();

    if (!canEdit || !selectedFile || uploading) return;

    const id = item.itemId;
    const file = selectedFile;

    uploading = true;
    error = "";
    status = "";

    try {
      const result = await uploadCover(id, file);

      if (!active || item.itemId !== id) return;

      item = { ...item, imageUrl: result.imageUrl };
      failedUrl = null;
      selectedFile = null;
      editing = false;
      status = "圖片已更新。";
    } catch {
      if (active && item.itemId === id) {
        error = "圖片更新失敗，請稍後重試。";
      }
    } finally {
      if (active) uploading = false;
    }
  }
</script>

<section aria-label="物品封面" class="relative min-w-0 lg:sticky lg:top-4">
  {#if !editing || !canEdit}
    <div
      class="flex aspect-[4/3] w-full items-start justify-center lg:aspect-auto lg:h-[max(12rem,calc(100dvh-15rem))]"
    >
      <div
        class="relative flex max-h-full max-w-full items-center justify-center"
      >
        {#if item.imageUrl && failedUrl !== item.imageUrl}
          {@const imageUrl = item.imageUrl}
          <img
            src={imageUrl}
            alt={`${item.name}的封面`}
            class="block h-auto w-auto max-h-[70dvh] max-w-full object-contain lg:max-h-[max(12rem,calc(100dvh-15rem))]"
            onerror={() => {
              failedUrl = imageUrl;
            }}
          />
        {:else}
          <svg
            aria-label={item.imageUrl ? "封面無法顯示" : "尚未提供封面"}
            role="img"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            stroke-width="1.5"
            class="h-16 w-16 text-slate-600"
          >
            <rect x="3" y="3" width="18" height="18" rx="3" />
            <circle cx="8.5" cy="8.5" r="1.5" />
            <path d="m3 17 5-5 4 4 4-6 5 7" />
          </svg>
        {/if}
      </div>
    </div>
  {/if}

  {#if canEdit}
    {#if editing}
      <form
        onsubmit={saveCover}
        aria-busy={uploading}
        class="mt-4 space-y-4 rounded-xl border border-white/10 bg-white/5 p-5"
      >
        <h2 class="text-lg font-semibold">更換物品圖片</h2>

        <ItemCoverPicker
          bind:file={selectedFile}
          currentImageUrl={item.imageUrl ?? null}
          disabled={uploading}
          fullWidth
        />

        {#if error}
          <Alert message={error} />
        {/if}

        <div class="flex flex-wrap justify-end gap-3">
          <button
            type="button"
            disabled={uploading}
            onclick={cancelEdit}
            class="rounded-lg border border-white/15 px-4 py-2 text-sm hover:bg-white/5 disabled:opacity-50"
          >
            取消
          </button>

          <button
            type="submit"
            disabled={uploading || !selectedFile}
            class="rounded-lg bg-sky-400 px-4 py-2 text-sm font-semibold text-slate-950 hover:bg-sky-300 disabled:cursor-not-allowed disabled:opacity-50"
          >
            {uploading ? "儲存中…" : "儲存圖片"}
          </button>
        </div>
      </form>
    {:else}
      <div class="mt-4 flex justify-end">
        <button
          type="button"
          onclick={startEdit}
          class="rounded-lg border border-white/15 bg-white/5 px-4 py-2 text-sm font-medium hover:bg-white/10 focus-visible:outline-2 focus-visible:outline-sky-400"
        >
          {item.imageUrl ? "更換圖片" : "新增圖片"}
        </button>
      </div>
    {/if}
  {/if}

  <p role="status" class="mt-3 text-sm text-emerald-300">
    {status}
  </p>
</section>
