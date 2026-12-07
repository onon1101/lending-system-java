<script lang="ts">
  import { goto } from "$app/navigation";
  import { logout } from "$lib/features/auth/api/logout";
  import AppIcon from "$lib/features/dashboard/components/AppIcon.svelte";
  import {
    clearTokens,
    getRefreshToken,
  } from "$lib/infrastructure/storage/token-storage";

  let busy = $state(false);

  async function signOut() {
    if (busy) return;

    busy = true;

    try {
      const refreshToken = getRefreshToken();

      if (refreshToken) {
        await logout({ refreshToken });
      }
    } catch {
      // 遠端登出失敗時，仍清除本機登入資訊。
    } finally {
      clearTokens();

      try {
        await goto("/login");
      } finally {
        busy = false;
      }
    }
  }
</script>

<button
  type="button"
  onclick={signOut}
  disabled={busy}
  aria-busy={busy}
  class="flex min-h-11 w-full items-center gap-3
    rounded-control px-4 py-3 text-left text-sm
    text-content-muted transition-colors
    hover:bg-surface-hover hover:text-content
    disabled:opacity-50"
>
  <AppIcon name="logout" />
  {busy ? "登出中…" : "登出"}
</button>
