<script lang="ts">
  import { authenticatedRequestVoid } from "$lib/infrastructure/http/authenticated-fetch";
  import { untrack } from "svelte";
  import type { ItemDetail } from "../../types/item.types";
  import UpdateItemForm from "../UpdateItemForm.svelte";
  import ItemDetailHeader from "./ItemDetailHeader.svelte";
  import ItemDetailInformation from "./ItemDetailInformation.svelte";

  let {
    item = $bindable(),
    publicView = false,
    startEditing = false,
    oneditcover,
  }: {
    item: ItemDetail;
    publicView?: boolean;
    startEditing?: boolean;
    oneditcover: () => void;
  } = $props();

  let editing = $state(untrack(() => startEditing && !publicView));
  let updateStatus = $state("");
  let selling = $state(false);
  let sellError = $state("");

  async function sell() {
    if (selling) return;
    selling = true;
    sellError = "";
    try {
      await authenticatedRequestVoid(`/api/v1/items/${encodeURIComponent(item.itemId)}/sell`, { method: "POST" });
      item = { ...item, availability: "SOLD", canRequestBorrow: false };
      editing = false;
      updateStatus = "物品已標記為已出售。";
    } catch {
      sellError = "標記出售失敗，請稍後重試。";
    } finally {
      selling = false;
    }
  }

  const canEdit = $derived(!publicView && item.ownedByCurrentUser);
  const showEditor = $derived(editing && canEdit);

  function startEdit() {
    editing = true;
    updateStatus = "";
  }

  function handleSaved(updatedItem: ItemDetail) {
    if (item.itemId !== updatedItem.itemId) return;

    item = updatedItem;

    editing = false;
    updateStatus = "物品資料已更新。";
  }
</script>

<div class="panel min-w-0 space-y-8">
  <ItemDetailHeader
    {item}
    {publicView}
    editing={showEditor}
    onedit={startEdit}
    {oneditcover}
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

      <p class="whitespace-pre-wrap wrap-anywhere leading-7 text-content">
        {item.description || "尚未提供物品描述。"}
      </p>
    </section>
  {/if}

  <p role="status" class="text-sm text-success">
    {updateStatus}
  </p>

  <ItemDetailInformation {item} />
  {#if !publicView && item.ownedByCurrentUser && item.availability !== "SOLD"}
    <button type="button" class="button w-full bg-red-600 text-white hover:bg-red-700 disabled:opacity-50"
      disabled={selling} onclick={sell}>
      {selling ? "處理中…" : "已賣出"}
    </button>
  {/if}
  {#if sellError}<p role="alert" class="text-danger">{sellError}</p>{/if}
</div>
