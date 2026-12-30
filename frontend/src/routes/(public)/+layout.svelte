<script lang="ts">
  import ContentGate from "$lib/shared/components/layout/ContentGate.svelte";
  import { page as contentRoute } from "$app/state";
  import type { Snippet } from "svelte";
  import { onMount } from "svelte";
  import { page } from "$app/state";

  import AppShell from "$lib/app/components/AppShell.svelte";
  import { getAccessToken } from "$lib/infrastructure/storage/token-storage";
  import PageContainer from "$lib/shared/components/layout/PageContainer.svelte";
  import AuthLayout from "$lib/shared/components/layout/AuthLayout.svelte";

  let { children }: { children: Snippet } = $props();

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
      <PageContainer>
        {#key contentRoute.url.pathname}
        <ContentGate>{@render children()}</ContentGate>
      {/key}
      </PageContainer>
    </AppShell>
  {:else}
    <main class="min-h-dvh bg-page text-content">
      <PageContainer>
        {#key contentRoute.url.pathname}
        <ContentGate>{@render children()}</ContentGate>
      {/key}
      </PageContainer>
    </main>
  {/if}
{:else}
  <AuthLayout>
    {#key contentRoute.url.pathname}
        <ContentGate>{@render children()}</ContentGate>
      {/key}
  </AuthLayout>
{/if}
