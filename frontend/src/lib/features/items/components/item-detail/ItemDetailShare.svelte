<script lang="ts">
  import AppIcon from "$lib/features/dashboard/components/AppIcon.svelte";
  import { onDestroy } from "svelte";
  import { shareItem } from "../../utils/share-item";

  let { itemId }: { itemId: string } = $props();

  let status = $state("");
  let manualUrl = $state("");
  let sharing = $state(false);
  let active = true;

  onDestroy(() => {
    active = false;
  });

  async function share() {
    if (sharing) return;

    const id = itemId;
    sharing = true;
    status = "";
    manualUrl = "";

    try {
      const result = await shareItem(id);

      if (!active || itemId !== id) return;

      status = result.message;
      manualUrl = result.manualUrl;
    } finally {
      if (active) sharing = false;
    }
  }
</script>

<button
  type="button"
  onclick={share}
  disabled={sharing}
  aria-label="分享物品"
  title="分享物品"
  class="icon-button disabled:opacity-50"
>
  <AppIcon name="share" />
</button>

<div role="status" class="order-last basis-full text-sm text-content-muted empty:hidden">
  {status}
</div>

{#if manualUrl}
  <input
    aria-label="分享連結"
    class="order-last form-input text-sm"
    readonly
    value={manualUrl}
    onfocus={(event) => event.currentTarget.select()}
  />
{/if}
