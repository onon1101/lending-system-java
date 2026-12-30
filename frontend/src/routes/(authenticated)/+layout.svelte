<script lang="ts">
  import ContentGate from "$lib/shared/components/layout/ContentGate.svelte";
  import { page as contentRoute } from "$app/state";
  import { goto } from "$app/navigation";
  import { onMount } from "svelte";
  import AppShell from "$lib/app/components/AppShell.svelte";
  import { getAccessToken } from "$lib/infrastructure/storage/token-storage";
  import { provideItemDraftState } from "$lib/features/items/state/item-draft-state.svelte";

  let { children } = $props();
  let ready = $state(false);

  provideItemDraftState();

  onMount(() => {
    if (!getAccessToken()) {
      void goto("/login");
      return;
    }
    ready = true;
  });
</script>

{#if ready}
  <AppShell>
    {#key contentRoute.url.pathname}
        <ContentGate>{@render children()}</ContentGate>
      {/key}
  </AppShell>
{/if}
