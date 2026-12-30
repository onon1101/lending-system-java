<script lang="ts">
  import { modal } from "$lib/shared/actions/modal";
  import { overlay } from "$lib/shared/transitions/overlay";
  import type { OrderRole } from '../api/list-orders';
  import { actions, actionTone, createOrderActions, getOrderActions } from '../order-actions.svelte';
  import { buttonClass } from '../orders-page.svelte';

  let { orderId, itemName, role, status, onUpdated }: {
    orderId: string;
    itemName: string;
    role: OrderRole;
    status: string;
    onUpdated: (message: string) => void;
  } = $props();

  const controller = createOrderActions(() => ({ orderId, role, status, onUpdated }));
  const confirmationId = $props.id();
  const available = $derived(getOrderActions(role, status));
  const actionClass = 'inline-flex min-h-11 items-center rounded-lg border px-4 py-2 text-sm font-medium focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brand disabled:opacity-60';
</script>

{#if available.length}
  <div class="mt-4">
    <div role="group" aria-label="{itemName}的訂單操作" class="flex flex-wrap justify-end gap-2">
      {#each available as action (action)}
        <button type="button" value={action} class="{actionClass} {actionTone(action)}"
          aria-haspopup="dialog"
          aria-controls={controller.selected === action ? confirmationId : undefined}
          disabled={controller.busy} onclick={controller.pick}>
          {actions[action].label}
        </button>
      {/each}
    </div>

    {#if controller.selected}
      {@const action = controller.selected}
      <dialog
        id={confirmationId}
        use:modal
        transition:overlay
        oncancel={controller.onDialogCancel}
        aria-labelledby="{confirmationId}-title"
        aria-describedby="{confirmationId}-description"
        aria-busy={controller.busy}
        class="overlay-dialog fixed inset-x-0 top-4 bottom-auto mx-auto w-[calc(100%_-_2rem)]
          max-w-lg rounded-xl border border-border bg-surface p-5 text-content shadow-xl
          backdrop:bg-slate-950/65"
      >
        <h3 id="{confirmationId}-title" class="break-words font-semibold text-content">
          {actions[action].label}「{itemName}」
        </h3>
        <p id="{confirmationId}-description" class="mt-1 text-sm text-content-muted">{actions[action].description}</p>
        {#if controller.error}
          <p role="alert" class="mt-3 text-sm text-danger">{controller.error}</p>
        {/if}
        <div class="mt-4 flex flex-wrap justify-end gap-2">
          <button type="button" class={buttonClass} disabled={controller.busy}
            onclick={controller.dismiss}>返回訂單</button>
          <button type="button" class="{actionClass} {actionTone(action)}" disabled={controller.busy}
            onclick={controller.submit}>{controller.busy ? '處理中…' : actions[action].confirm}</button>
        </div>
      </dialog>
    {/if}
  </div>
{/if}
