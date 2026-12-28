<script lang="ts">
  import { onDestroy } from "svelte";
  import { Alert } from "$lib/shared/components";
  import { uploadCover } from "../../api/upload-cover";
  import type { ItemDetail } from "../../types/item.types";
  import ItemCoverPicker from "../ItemCoverPicker.svelte";

  let {
    item = $bindable(),
    onclose,
  }: {
    item: ItemDetail;
    onclose: () => void;
  } = $props();

  let selectedFile = $state<File | null>(null);
  let uploading = $state(false);
  let error = $state("");
  let active = true;

  onDestroy(() => {
    active = false;
  });

  async function saveCover(event: SubmitEvent) {
    event.preventDefault();

    if (!selectedFile || uploading) return;

    const id = item.itemId;
    const file = selectedFile;

    uploading = true;
    error = "";

    try {
      const result = await uploadCover(id, file);

      if (!active || item.itemId !== id) return;

      item = { ...item, imageUrl: result.imageUrl };
      onclose();
    } catch {
      if (active && item.itemId === id) {
        error = "圖片更新失敗，請稍後重試。";
      }
    } finally {
      if (active) uploading = false;
    }
  }
</script>

  <form
    onsubmit={saveCover}
    aria-busy={uploading}
    class="min-w-0 space-y-4 rounded-2xl border border-white/10 bg-white/5 p-5 sm:p-6"
  >
    <h2 class="text-lg font-semibold">{item.imageUrl ? "更換物品圖片" : "新增物品圖片"}</h2>

    <ItemCoverPicker
      bind:file={selectedFile}
      currentImageUrl={item.imageUrl ?? null}
      disabled={uploading}
      fullWidth
      viewportHeight
    />

    {#if error}
      <Alert message={error} />
    {/if}

    <div class="flex flex-wrap justify-end gap-3">
      <button
        type="button"
        disabled={uploading}
        onclick={onclose}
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
