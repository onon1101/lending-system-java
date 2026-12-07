<script lang="ts">
  import AppBrand from "./AppBrand.svelte";
  import SidebarAccount from "./SidebarAccount.svelte";
  import SidebarNavigation from "./SidebarNavigation.svelte";

  type Props = {
    open?: boolean;
    onClose: () => void;
  };

  let { open = false, onClose }: Props = $props();

  let dialog = $state<HTMLDialogElement>();

  $effect(() => {
    if (!open || !dialog) return;

    const media = window.matchMedia("(min-width: 1024px)");

    if (media.matches) {
      onClose();
      return;
    }

    const element = dialog;
    const previousOverflow = document.body.style.overflow;

    element.showModal();
    document.body.style.overflow = "hidden";

    function handleResize(event: MediaQueryListEvent) {
      if (event.matches) onClose();
    }

    media.addEventListener("change", handleResize);

    return () => {
      media.removeEventListener("change", handleResize);
      document.body.style.overflow = previousOverflow;
      element.close();
    };
  });
</script>

<aside
  aria-label="側邊欄"
  class="fixed inset-y-0 left-0 hidden w-60 flex-col
    border-r border-border bg-surface lg:flex"
>
  <div class="px-5 py-6">
    <AppBrand />
  </div>

  <div class="flex min-h-0 flex-1 flex-col overflow-y-auto px-4 pb-6">
    <SidebarNavigation />

    <div class="mt-auto pt-8">
      <SidebarAccount />
    </div>
  </div>
</aside>

<dialog
  bind:this={dialog}
  id="app-sidebar"
  aria-label="側邊欄"
  onclose={onClose}
  onclick={(event) => {
    if (event.target === event.currentTarget) onClose();
  }}
  class="fixed inset-0 m-0 h-dvh max-h-none w-full max-w-none
    border-0 bg-transparent p-0 text-content
    backdrop:bg-black/40"
>
  <aside
    class="flex h-full w-72 max-w-[85vw] flex-col
      border-r border-border bg-surface shadow-panel"
  >
    <div class="flex items-center justify-between gap-3 px-5 py-5">
      <AppBrand onclick={onClose} />

      <button
        type="button"
        onclick={onClose}
        aria-label="關閉側邊欄"
        class="grid size-11 shrink-0 place-items-center
          rounded-control text-content-muted
          hover:bg-surface-hover hover:text-content"
      >
        <svg
          width="20"
          height="20"
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          stroke-width="2"
          stroke-linecap="round"
          aria-hidden="true"
        >
          <path d="m6 6 12 12M6 18 18 6" />
        </svg>
      </button>
    </div>

    <div class="flex min-h-0 flex-1 flex-col overflow-y-auto px-4 pb-6">
      <SidebarNavigation onNavigate={onClose} />

      <div class="mt-auto pt-8">
        <SidebarAccount onNavigate={onClose} />
      </div>
    </div>
  </aside>
</dialog>
