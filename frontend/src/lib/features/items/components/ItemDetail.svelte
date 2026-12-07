<!-- ItemDetail.svelte -->
<script lang="ts">
  import { Alert, LoadingIndicator } from "$lib/shared/components";
  import type { ItemDetail } from "../types/item.types";
  import {
    loadItemDetail,
    getItemDetailLoadError,
  } from "../utils/load-item-detail";
  import ItemDetailContent from "./item-detail/ItemDetailContent.svelte";
  import ItemDetailCover from "./item-detail/ItemDetailCover.svelte";

  let {
    itemId,
    publicView = false,
    startEditing = false,
  }: {
    itemId: string;
    publicView?: boolean;
    startEditing?: boolean;
  } = $props();

  let item = $state<ItemDetail | null>(null);
  let loadError = $state("");

  $effect(() => {
    const id = itemId;
    const isPublic = publicView;
    const controller = new AbortController();

    item = null;
    loadError = "";

    void loadItemDetail(id, isPublic, controller.signal)
      .then((result) => {
        if (!controller.signal.aborted) item = result;
      })
      .catch((error: unknown) => {
        if (!controller.signal.aborted) {
          loadError = getItemDetailLoadError(error, isPublic);
        }
      });

    return () => controller.abort();
  });
</script>

{#if loadError}
  <Alert message={loadError} />
{:else if !item}
  <LoadingIndicator />
{:else}
  {#key `${publicView}:${item.itemId}`}
    <article
      class="grid items-start gap-6 lg:grid-cols-[minmax(0,3fr)_minmax(0,7fr)]"
    >
      <ItemDetailContent bind:item {publicView} {startEditing} />
      <ItemDetailCover bind:item {publicView} />
    </article>
  {/key}
{/if}
