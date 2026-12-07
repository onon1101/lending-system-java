<script lang="ts">
  import { untrack } from "svelte";
  import type { ItemDetail } from "../../types/item.types";
  import UpdateItemForm from "../UpdateItemForm.svelte";
  import ItemLoanHistory from "../ItemLoanHistory.svelte";
  import ItemDetailHeader from "./ItemDetailHeader.svelte";
  import ItemDetailInformation from "./ItemDetailInformation.svelte";

  let {
    item = $bindable(),
    publicView = false,
    startEditing = false,
  }: {
    item: ItemDetail;
    publicView?: boolean;
    startEditing?: boolean;
  } = $props();

  let editing = $state(untrack(() => startEditing && !publicView));
  let updateStatus = $state("");

  const canEdit = $derived(!publicView && item.ownedByCurrentUser);
  const showEditor = $derived(editing && canEdit);

  function startEdit() {
    editing = true;
    updateStatus = "";
  }

  function handleSaved(updatedItem: ItemDetail) {
    if (item.itemId !== updatedItem.itemId) return;

    item = {
      ...item,
      name: updatedItem.name,
      description: updatedItem.description,
      updatedAt: updatedItem.updatedAt,
    };

    editing = false;
    updateStatus = "物品資料已更新。";
  }
</script>

<div
  class="min-w-0 space-y-8 rounded-2xl border border-white/10 bg-white/5 p-5 sm:p-6"
>
  <ItemDetailHeader
    {item}
    {publicView}
    editing={showEditor}
    onedit={startEdit}
  />

  {#if showEditor}
    <UpdateItemForm
      {item}
      oncancel={() => {
        editing = false;
      }}
      onsaved={handleSaved}
    />
  {:else}
    <section aria-labelledby="item-description-heading" class="space-y-3">
      <h2 id="item-description-heading" class="text-lg font-semibold">
        物品描述
      </h2>

      <p class="whitespace-pre-wrap break-words leading-7 text-slate-300">
        {item.description || "尚未提供物品描述。"}
      </p>
    </section>
  {/if}

  <p role="status" class="text-sm text-emerald-300">
    {updateStatus}
  </p>

  <ItemDetailInformation {item} />

  {#if canEdit}
    <ItemLoanHistory itemId={item.itemId} />
  {/if}
</div>
