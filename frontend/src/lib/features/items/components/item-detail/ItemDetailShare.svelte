<script lang="ts">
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
  class="rounded-lg border border-white/15 px-4 py-2 text-sm hover:bg-white/5 disabled:opacity-50"
>
  分享物品
</button>

<div role="status" class="text-sm text-slate-300">
  {status}
</div>

{#if manualUrl}
  <input
    aria-label="分享連結"
    class="w-full rounded-lg border border-white/15 bg-slate-950 px-3 py-2 text-sm"
    readonly
    value={manualUrl}
    onfocus={(event) => event.currentTarget.select()}
  />
{/if}
