<script lang="ts">
  import type { Snippet } from "svelte";
  import AppHeader from "./AppHeader.svelte";
  import AppSidebar from "./AppSidebar.svelte";

  let { children }: { children: Snippet } = $props();

  let sidebarOpen = $state(false);

  function closeSidebar() {
    sidebarOpen = false;
  }
</script>

<div class="min-h-dvh bg-page text-content">
  <a
    href="#main-content"
    class="sr-only focus:not-sr-only focus:absolute
      focus:top-4 focus:left-4 focus:z-50
      focus:rounded-control focus:bg-surface
      focus:px-4 focus:py-3 focus:text-content"
  >
    跳至主要內容
  </a>

  <AppSidebar open={sidebarOpen} onClose={closeSidebar} />

  <div class="flex min-h-dvh min-w-0 flex-col lg:pl-60">
    <AppHeader
      {sidebarOpen}
      onOpenSidebar={() => {
        sidebarOpen = true;
      }}
    />

    <main id="main-content" class="min-w-0 flex-1">
      {@render children()}
    </main>
  </div>
</div>
