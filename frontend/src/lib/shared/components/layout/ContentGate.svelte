<script lang="ts">
  import { onMount, type Snippet } from "svelte";
  import { provideContentLoading } from "./content-loading.svelte";

  let { children }: { children: Snippet } = $props();
  const loading = provideContentLoading();
  let mounted = $state(false);
  const busy = $derived(!mounted || loading.pending);
  onMount(() => { mounted = true; });
</script>

<div aria-busy={busy}>
  {#if busy}
    <div class="min-h-64" aria-hidden="true"></div>
  {/if}
  <div hidden={busy} inert={busy}>
    {@render children()}
  </div>
</div>
