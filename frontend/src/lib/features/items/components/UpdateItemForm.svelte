<script lang="ts">
  import { untrack } from "svelte";
  import { Alert, FormInput } from "$lib/shared/components";
  import { updateItem } from "../api/update-item";
  import type { ItemDetail } from "../types/item.types";
  import FormLabel from "$lib/shared/components/forms/FormLabel.svelte";

  let {
    item,
    oncancel,
    onsaved,
  }: {
    item: ItemDetail;
    oncancel: () => void;
    onsaved: (item: ItemDetail) => void;
  } = $props();

  let name = $state(untrack(() => item.name));
  let description = $state(untrack(() => item.description));
  let saving = $state(false);
  let error = $state("");
  const changed = $derived(
    name.trim() !== item.name || description !== item.description,
  );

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
    <div>
      <FormLabel for="edit-item-name">物品名稱</FormLabel>
      <FormInput
        id="edit-item-name"
        bind:value={name}
        maxlength={100}
        required
      />
    </div>

    <div>
      <FormLabel for="edit-item-description">物品描述</FormLabel>
      <textarea
        id="edit-item-description"
        class="form-input resize-y"
        bind:value={description}
        rows={7}
        maxlength={2000}
        aria-describedby="edit-description-count"></textarea>
      <p
        id="edit-description-count"
        class="mt-1 text-right text-xs text-content-muted"
      >
        {description.length} / 2000
      </p>
    </div>

    {#if error}
      <Alert message={error} />
    {/if}

    <div class="flex flex-wrap justify-end gap-3">
      <button type="button" class="button button-secondary" onclick={oncancel}>
        取消
      </button>
      <button
        type="submit"
        class="button button-primary"
        disabled={!changed || !name.trim()}
      >
        {saving ? "儲存中…" : "儲存變更"}
      </button>
    </div>
  </fieldset>
</form>
