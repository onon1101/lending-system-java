<script lang="ts">
  import AppIcon from "$lib/features/dashboard/components/AppIcon.svelte";
  import { onDestroy } from "svelte";
  import { shareItem } from "../../utils/share-item";
  import Toast from "../../../../shared/components/feedback/Toast.svelte";

  let { itemId, menuItem = false }: { itemId: string; menuItem?: boolean } = $props();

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

      status = result.manualUrl ? result.message : "連結已複製成功";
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
  class={menuItem ? "item-action" : "button button-secondary min-w-0 px-2 disabled:opacity-50"}
>
  <AppIcon name="share" size={18} />
  分享物品
</button>

{#if status}
  <Toast
    title={manualUrl ? "請手動複製" : "複製成功"}
    message={status}
    type={manualUrl ? "info" : "success"}
    duration={3000}
    onDismiss={() => (status = "")}
  />
{/if}

{#if manualUrl}
  <input
    aria-label="分享連結"
    class="order-last col-span-2 w-full min-w-0 form-input text-sm"
    readonly
    value={manualUrl}
    onfocus={(event) => event.currentTarget.select()}
  />
{/if}
