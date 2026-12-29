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
  class="panel min-w-0 space-y-4 text-content"
>
  <h2 class="text-lg font-semibold">
    {item.imageUrl ? "更換物品圖片" : "新增物品圖片"}
  </h2>

  <ItemCoverPicker
    bind:file={selectedFile}
    currentImageUrl={item.imageUrl ?? null}
    isAdult={item.isAdult}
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
      class="button button-secondary"
      disabled={uploading}
      onclick={onclose}
    >
      取消
    </button>

    <button
      type="submit"
      class="button button-primary"
      disabled={uploading || !selectedFile}
    >
      {uploading ? "儲存中…" : "儲存圖片"}
    </button>
  </div>
</form>
