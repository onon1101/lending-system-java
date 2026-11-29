<script lang="ts">
  import { page } from "$app/state";
  import { navigationItems } from "../navigation/navigation-items";

  let { open = false, onClose }: { open?: boolean; onClose: () => void } = $props();
  let dialog: HTMLDialogElement;

  $effect(() => {
    if (open) {
      dialog.showModal();
      const previousOverflow = document.body.style.overflow;
      document.body.style.overflow = "hidden";
      return () => {
        document.body.style.overflow = previousOverflow;
        dialog.close();
      };
    }
  });

  function isActive(href: string) {
    const path = page.url.pathname;

    if (href === "/items") {
      return (
        path === "/dashboard" ||
        (path.startsWith("/items") && path !== "/items/create")
      );
    }

    return path === href || path.startsWith(`${href}/`);
  }
</script>

<dialog
  bind:this={dialog}
  id="app-sidebar"
  aria-label="側邊欄"
  onclose={onClose}
  onclick={(event) => {
    if (event.target === event.currentTarget) onClose();
  }}
  class="fixed inset-0 m-0 h-dvh max-h-none w-full max-w-none border-0 bg-transparent p-0 text-slate-100 backdrop:bg-black/60"
>
  <aside class="flex h-full w-72 max-w-[85vw] flex-col overflow-y-auto border-r border-white/10 bg-slate-900 shadow-2xl">
    <div class="flex items-center justify-between border-b border-white/10 p-5">
      <span class="font-bold">Lending System</span>
      <button
        type="button"
        onclick={onClose}
        aria-label="關閉側邊欄"
        class="rounded-lg px-3 py-2 hover:bg-white/10 focus-visible:outline-2 focus-visible:outline-sky-400"
      >✕</button>
    </div>
  <nav
    aria-label="主要導覽"
    class="flex flex-col gap-2 p-5"
  >
    {#each navigationItems as item}
      {@const active = isActive(item.href)}
      <a
        href={item.href}
        onclick={onClose}
        aria-current={active ? "page" : undefined}
        class={[
          "rounded-xl px-4 py-3 text-sm font-medium transition-colors",
          "focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-sky-400",
          active
            ? "bg-sky-500/15 text-sky-300"
            : "text-slate-300 hover:bg-white/10 hover:text-white",
        ]}>{item.label}</a
      >
    {/each}
  </nav>
  </aside>
</dialog>
