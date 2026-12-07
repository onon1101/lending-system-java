<script lang="ts">
  import { untrack } from "svelte";
  import { Alert } from "$lib/shared/components";
  import { updateItem } from "../api/update-item";
  import type { ItemDetail } from "../types/item.types";

  let { item, oncancel, onsaved }: {
    item: ItemDetail;
    oncancel: () => void;
    onsaved: (item: ItemDetail) => void;
  } = $props();

  let name = $state(untrack(() => item.name));
  let description = $state(untrack(() => item.description));
  let saving = $state(false);
  let error = $state("");
  const changed = $derived(name.trim() !== item.name || description !== item.description);

  async function save(event: SubmitEvent) {
    event.preventDefault();
    if (saving || !changed || !name.trim()) return;
    const original = item;
    const body = { itemId: original.itemId, name: name.trim(), description };
    saving = true;
    error = "";
    try {
      const result = await updateItem(body);
      onsaved({
        ...original,
        name: result.name ?? body.name,
        description: result.description ?? body.description,
        updatedAt: result.updatedAt ?? original.updatedAt,
      });
    } catch {
      error = "儲存失敗，已保留你的修改，請稍後重試。";
    } finally {
      saving = false;
    }
  }
</script>

<form onsubmit={save} aria-busy={saving} class="space-y-5">
  <h2 class="text-lg font-semibold">編輯物品</h2>
  <fieldset disabled={saving} class="min-w-0 space-y-5">
    <label class="block space-y-2">
      <span class="text-sm font-medium">物品名稱</span>
      <input bind:value={name} required maxlength={100}
        class="w-full rounded-lg border border-white/20 bg-slate-950 px-3 py-2 focus-visible:outline-sky-400" />
    </label>
    <label class="block space-y-2">
      <span class="text-sm font-medium">物品描述</span>
      <textarea bind:value={description} rows={7} maxlength={2000}
        class="w-full resize-y rounded-lg border border-white/20 bg-slate-950 px-3 py-2 focus-visible:outline-sky-400"></textarea>
      <span class="block text-right text-xs text-slate-400">{description.length} / 2000</span>
    </label>
    {#if error}<Alert message={error} />{/if}
    <div class="flex flex-wrap justify-end gap-3">
      <button type="button" onclick={oncancel}
        class="rounded-lg border border-white/20 px-4 py-2 text-sm hover:bg-white/5">取消</button>
      <button type="submit" disabled={!changed || !name.trim()}
        class="rounded-lg bg-sky-400 px-4 py-2 text-sm font-semibold text-slate-950 hover:bg-sky-300 disabled:cursor-not-allowed disabled:opacity-50">
        {saving ? "儲存中…" : "儲存變更"}
      </button>
    </div>
  </fieldset>
</form>
