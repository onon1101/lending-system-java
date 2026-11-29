<script lang="ts">
  import type { Snippet } from "svelte";
  import AppHeader from "./AppHeader.svelte";
  import AppSidebar from "./AppSidebar.svelte";
  let { children }: { children: Snippet } = $props();
  let sidebarOpen = $state(false);
</script>

<div class="min-h-screen bg-slate-950 text-slate-100">
  <AppSidebar open={sidebarOpen} onClose={() => (sidebarOpen = false)} />

  <AppHeader {sidebarOpen} onOpenSidebar={() => (sidebarOpen = true)} />
  <main>{@render children()}</main>
</div>
