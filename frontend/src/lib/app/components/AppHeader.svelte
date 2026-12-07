<script lang="ts">
  import { page } from "$app/state";
  import { navigationItems } from "../navigation/navigation-items";
  import AppBrand from "./AppBrand.svelte";
  import SignOutButton from "./SignOutButton.svelte";

  type Props = {
    sidebarOpen: boolean;
    onOpenSidebar: () => void;
  };

  let { sidebarOpen, onOpenSidebar }: Props = $props();

  let pageTitle = $derived(
    navigationItems.find((item) => item.href === page.url.pathname)?.label ??
      "物品借閱系統",
  );
</script>

<header class="border-b border-border bg-surface">
  <div
    class="flex min-h-20 items-center justify-between
      gap-4 px-4 sm:px-6 lg:px-8"
  >
    <div class="flex min-w-0 items-center gap-2">
      <button
        type="button"
        onclick={onOpenSidebar}
        aria-controls="app-sidebar"
        aria-expanded={sidebarOpen}
        aria-label="開啟側邊欄"
        class="grid size-11 shrink-0 place-items-center
          rounded-control text-content-muted
          hover:bg-surface-hover hover:text-content lg:hidden"
      >
        <svg
          width="22"
          height="22"
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          stroke-width="2"
          stroke-linecap="round"
          aria-hidden="true"
        >
          <path d="M4 6h16M4 12h16M4 18h16" />
        </svg>
      </button>

      <div class="lg:hidden">
        <AppBrand />
      </div>

      <span class="hidden text-sm font-medium text-content lg:block">
        {pageTitle}
      </span>
    </div>
  </div>
</header>
