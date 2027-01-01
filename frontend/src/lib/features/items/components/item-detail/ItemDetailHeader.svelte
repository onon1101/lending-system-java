<script lang="ts">
  import AppIcon from "$lib/features/dashboard/components/AppIcon.svelte";
  import ManualLoanLink from "$lib/features/orders/components/ManualLoanLink.svelte";
  import type { ItemDetail } from "../../types/item.types";
  import {
    getAvailabilityClass,
    getAvailabilityLabel,
  } from "../../utils/item-availability";
  import ItemDetailShare from "./ItemDetailShare.svelte";

  let {
    item,
    publicView = false,
    editing = false,
    onedit,
    oneditcover,
    onsell,
    ondelete,
    onavailabilitychange,
    changingAvailability = false,
    deleting = false,
    selling = false,
  }: {
    item: ItemDetail;
    publicView?: boolean;
    editing?: boolean;
    onedit: () => void;
    oneditcover: () => void;
    onsell: () => void;
    ondelete: () => void;
    onavailabilitychange: () => void;
    changingAvailability?: boolean;
    deleting?: boolean;
    selling?: boolean;
  } = $props();

  const canEdit = $derived(!publicView && item.ownedByCurrentUser);
  const operationBusy = $derived(selling || deleting || changingAvailability);
  const coverLabel = $derived(item.imageUrl ? "更換圖片" : "新增圖片");
  let actions = $state<HTMLDetailsElement>();

  function closeActions(restoreFocus = false) {
    if (!actions?.open) return;
    actions.open = false;
    if (restoreFocus) actions.querySelector("summary")?.focus();
  }
</script>

<svelte:window
  onclick={(event) => {
    if (event.target instanceof Node && !actions?.contains(event.target)) closeActions();
  }}
  onkeydown={(event) => {
    if (event.key === "Escape" && actions?.open) {
      event.preventDefault();
      closeActions(true);
    }
  }}
/>

<header class="relative space-y-4">
  <div class="flex flex-wrap items-center gap-3 pr-12">
    <span
      class={`rounded-full border px-3 py-1 text-xs font-medium ${getAvailabilityClass(
        item.availability,
      )}`}
    >
      {getAvailabilityLabel(item.availability)}
    </span>

    {#if item.ownedByCurrentUser}
      <span class="text-xs text-content-muted">你的物品</span>
    {/if}
  </div>

  {#if !editing}
    <h1 class="break-words text-3xl font-bold tracking-tight">
      {item.name}
    </h1>

    <details bind:this={actions} class="absolute right-0 top-0 z-20">
      <summary
        aria-label="物品操作"
        title="物品操作"
        class="action-trigger grid h-9 w-9 cursor-pointer place-items-center rounded-lg border border-border text-content-muted hover:bg-surface-muted hover:text-content focus-visible:outline-2 focus-visible:outline-offset-2"
      >
        <span aria-hidden="true" class="flex gap-[3px]">
          <span class="h-1 w-1 rounded-full bg-current"></span>
          <span class="h-1 w-1 rounded-full bg-current"></span>
          <span class="h-1 w-1 rounded-full bg-current"></span>
        </span>
      </summary>
      <nav aria-label="物品操作" class="absolute right-0 top-11 w-48 rounded-xl border border-border bg-surface p-1.5 shadow-xl">
        {#if canEdit}
          <ManualLoanLink {item} fromDetail menuItem disabled={operationBusy} />
          <button type="button" class="item-action" disabled={operationBusy} onclick={() => { closeActions(); onedit(); }}>
            <AppIcon name="edit" size={18} />
            編輯物品
          </button>
          <button type="button" class="item-action" disabled={operationBusy} onclick={() => { closeActions(true); oneditcover(); }}>
            <AppIcon name="image" size={18} />
            {coverLabel}
          </button>
        {/if}
        {#if canEdit && (item.availability === "AVAILABLE" || item.availability === "UNAVAILABLE")}
          <button
            type="button"
            class="item-action"
            disabled={operationBusy}
            onclick={() => { closeActions(true); onavailabilitychange(); }}
          >
            <AppIcon name="exchange" size={18} />
            {changingAvailability ? "切換中…" : item.availability === "AVAILABLE" ? "設為不可用" : "設為可用"}
          </button>
        {/if}
        <ItemDetailShare itemId={item.itemId} menuItem />
        <a
          href={`/items/${encodeURIComponent(item.itemId)}/history${publicView ? "?from=public" : ""}`}
          class="item-action"
        >
          <AppIcon name="history" size={18} />
          借閱歷史
        </a>
        {#if canEdit}
          <hr class="my-1 border-border" />
          {#if item.availability !== "SOLD"}
            <button type="button" class="item-action text-danger" disabled={operationBusy} onclick={() => { closeActions(true); onsell(); }}>
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" aria-hidden="true"><path d="M3 3h9l10 10-9 9L3 12Z" /><circle cx="8" cy="8" r="1" /></svg>
              {selling ? "處理中…" : "標記為已賣出"}
            </button>
          {/if}
          <button
            type="button"
            class="item-action text-danger"
            disabled={operationBusy}
            onclick={() => { closeActions(true); ondelete(); }}
          >
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M3 6h18M9 6V3h6v3M5 6l1 15h12l1-15M10 10v7M14 10v7" />
            </svg>
            {deleting ? "刪除中…" : "刪除物品"}
          </button>
        {/if}
      </nav>
    </details>

    {#if publicView && item.availability === "AVAILABLE"}
      <a href={`/public-items/${encodeURIComponent(item.itemId)}/borrow`} class="button button-primary w-full">
        申請借閱
      </a>
    {/if}
  {/if}
</header>

<style>
  details { margin-top: 0; }
  .action-trigger { list-style: none; }
  .action-trigger::-webkit-details-marker { display: none; }
  details[open] > summary { background: var(--surface-muted); color: var(--text); }
</style>
