<script lang="ts">
  import { page } from "$app/state";
  import { onMount } from "svelte";
  import AppShell from "$lib/app/components/AppShell.svelte";
  import { getAccessToken } from "$lib/infrastructure/storage/token-storage";
  import { PageContainer } from "$lib/shared/components";

  let { children } = $props();
  let mounted = $state(false);
  let isPublicItems = $derived(
    page.url.pathname === "/public-items" ||
      page.url.pathname.startsWith("/public-items/"),
  );

  onMount(() => {
    mounted = true;
  });
</script>

{#if isPublicItems}
  {#if mounted && Boolean(getAccessToken())}
    <AppShell>
      <PageContainer>{@render children()}</PageContainer>
    </AppShell>
  {:else}
    <main class="min-h-screen bg-slate-950 text-slate-100">
      <PageContainer>{@render children()}</PageContainer>
    </main>
  {/if}
{:else}
<main class="relative flex min-h-screen items-center justify-center overflow-hidden bg-slate-950 px-4 py-12 sm:px-6"><div aria-hidden="true" class="absolute inset-0 bg-[radial-gradient(circle_at_top_left,rgba(14,165,233,0.18),transparent_35%),radial-gradient(circle_at_bottom_right,rgba(99,102,241,0.16),transparent_35%)]"></div><div class="relative flex w-full justify-center">{@render children()}</div></main>
{/if}
