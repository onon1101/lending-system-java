<script lang="ts">
  import { authenticatedRequestVoid } from "$lib/infrastructure/http/authenticated-fetch";
  import { goto } from "$app/navigation";
  import { updateItem } from "../../api/update-item";
  import { readItemDetails, toItemDetailsForm } from "../../utils/item-details-form";
  import { deleteItem } from "../../api/delete-item";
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
  let deleting = $state(false);
  let deleteError = $state("");
  let changingAvailability = $state(false);
  let availabilityError = $state("");
  const operationBusy = $derived(selling || deleting || changingAvailability);

  async function sell() {
    if (!canEdit || operationBusy) return;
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

  async function removeItem() {
    if (!canEdit || operationBusy) return;
    if (!window.confirm(`確定要刪除「${item.name}」嗎？`)) return;

    deleting = true;
    deleteError = "";

    try {
      await deleteItem({ itemId: item.itemId });
    } catch {
      deleteError = "刪除物品失敗，請稍後重試。";
      deleting = false;
      return;
    }

    await goto("/items");
  }

  async function toggleAvailability() {
    if (!canEdit || operationBusy) return;
    if (item.availability !== "AVAILABLE" && item.availability !== "UNAVAILABLE") return;

    const original = item;
    const availability = original.availability === "AVAILABLE" ? "UNAVAILABLE" : "AVAILABLE";
    changingAvailability = true;
    availabilityError = "";
    updateStatus = "";
    sellError = "";
    deleteError = "";

    try {
      const details = readItemDetails(toItemDetailsForm(original));
      const result = await updateItem({
        itemId: original.itemId,
        name: original.name,
        description: original.description,
        ...details,
        availability,
      });
      if (item.itemId !== original.itemId) return;
      item = {
        ...item,
        ...details,
        availability,
        updatedAt: result.updatedAt ?? original.updatedAt,
      };
      updateStatus = availability === "AVAILABLE" ? "物品已設為可用。" : "物品已設為不可用。";
    } catch {
      if (item.itemId === original.itemId) {
        availabilityError = "切換可用狀態失敗，請稍後重試。";
      }
    } finally {
      changingAvailability = false;
    }
  }

  function startEdit() {
    if (operationBusy) return;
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
    oneditcover={() => { if (!operationBusy) oneditcover(); }}
    onsell={sell}
    {selling}
    ondelete={removeItem}
    {deleting}
    onavailabilitychange={toggleAvailability}
    {changingAvailability}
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
  {#if availabilityError}<p role="alert" class="text-danger">{availabilityError}</p>{/if}
  {#if deleteError}<p role="alert" class="text-danger">{deleteError}</p>{/if}
  {#if sellError}<p role="alert" class="text-danger">{sellError}</p>{/if}
</div>
