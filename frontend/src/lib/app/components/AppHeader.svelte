<script lang="ts">
  import { goto } from "$app/navigation";
  import { logout } from "$lib/features/auth/api/logout";
  import {
    clearTokens,
    getRefreshToken,
  } from "$lib/infrastructure/storage/token-storage";

  let { sidebarOpen, onOpenSidebar }: {
    sidebarOpen: boolean;
    onOpenSidebar: () => void;
  } = $props();

  let busy = $state(false);

  async function signOut() {
    busy = true;
    const refreshToken = getRefreshToken();
    try {
      if (refreshToken) await logout({ refreshToken });
    } catch {
      /* Local logout still completes. */
    } finally {
      clearTokens();
      busy = false;
      await goto("/login");
    }
  }
</script>

<header class="border-b border-white/10 bg-slate-950">
  <div
    class="mx-auto flex max-w-6xl items-center justify-between px-4 py-4 sm:px-6"
  >
    <div class="flex items-center gap-3">
      <button
        type="button"
        onclick={onOpenSidebar}
        aria-controls="app-sidebar"
        aria-expanded={sidebarOpen}
        aria-label="開啟側邊欄"
        class="rounded p-2 text-slate-200 hover:text-white focus-visible:outline-2 focus-visible:outline-sky-400"
      >
        <svg
          width="24"
          height="24"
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
      <a href="/dashboard" class="font-bold text-white">Lending System</a>
    </div>
    <button
      onclick={signOut}
      disabled={busy}
      class="rounded-lg border border-white/15 px-3 py-2 text-sm text-slate-200 hover:bg-white/10 disabled:opacity-50"
      >{busy ? "登出中..." : "登出"}</button
    >
  </div>
</header>
