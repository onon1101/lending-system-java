<!-- ItemDetail.svelte -->
<script lang="ts">
  import { trackContentLoading } from "$lib/shared/components/layout/content-loading.svelte";
  import { Alert, LoadingIndicator } from "$lib/shared/components";
  import {
    adultContent,
    acknowledgeAdultContent,
  } from "$lib/infrastructure/storage/adult-content.svelte";
  import type { ItemDetail } from "../types/item.types";
  import {
    loadItemDetail,
    getItemDetailLoadError,
  } from "../utils/load-item-detail";
  import ItemDetailContent from "./item-detail/ItemDetailContent.svelte";
  import ItemDetailCoverEditor from "./item-detail/ItemDetailCoverEditor.svelte";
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
  let editingCover = $state(false);
  let loadError = $state("");

  $effect(() => {
    const id = itemId;
    const isPublic = publicView;
    const controller = new AbortController();

    editingCover = false;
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
  trackContentLoading(() => !item && !loadError);
</script>

{#if loadError}
  <Alert message={loadError} />
{:else if !item}
  <LoadingIndicator />
{:else if item.isAdult && !adultContent.acknowledged}
  <section
    class="mx-auto flex max-w-lg flex-col items-center gap-6 rounded-xl border border-border bg-surface p-8 text-center"
    aria-labelledby="adult-content-title"
  >
    <h1 id="adult-content-title" class="text-2xl font-bold">以下內容為 18+</h1>
    <p class="text-content-muted">
      此頁面包含成人內容，你是否已滿 18 歲並同意進入？
    </p>
    <div class="flex justify-center gap-4">
      <button type="button" class="button button-primary" onclick={acknowledgeAdultContent}>
        是，進入
      </button>
      <a href={publicView ? "/public-items" : "/items"} class="button button-secondary">
        否，返回列表
      </a>
    </div>
  </section>
{:else}
  {#key `${publicView}:${item.itemId}`}
    <article
      class="grid items-start gap-6 lg:grid-cols-[minmax(0,3fr)_minmax(0,7fr)]"
    >
      <ItemDetailContent
        bind:item
        {publicView}
        {startEditing}
        oneditcover={() => (editingCover = true)}
      />
      {#if editingCover && !publicView && item.ownedByCurrentUser}
        <ItemDetailCoverEditor
          bind:item
          onclose={() => (editingCover = false)}
        />
      {:else}
        <ItemDetailCover {item} />
      {/if}
    </article>
  {/key}
{/if}
