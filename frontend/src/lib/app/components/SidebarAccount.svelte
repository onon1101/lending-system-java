<script lang="ts">
  import { page } from "$app/state";
  import { authState } from "$lib/features/auth/state/auth-state.svelte";
  import { getCurrentUser } from "$lib/features/users";
  import { onMount } from "svelte";
  import SignOutButton from "./SignOutButton.svelte";
  import Avator from "$lib/shared/components/display/Avator.svelte";

  type Props = {
    onNavigate?: () => void;
  };

  let { onNavigate }: Props = $props();

  const DEFAULT_USERNAME = "我的帳號";

  const username = $derived(
    authState.currentUser?.username ?? DEFAULT_USERNAME,
  );
  const avatarUrl = $derived(authState.currentUser?.avatarUrl ?? null);
  let isLightMode = $state(false);

  const isProfileActive = $derived(
    page.url.pathname === "/profile" ||
      page.url.pathname.startsWith("/profile/"),
  );

  async function loadCurrentUser() {
    const previousUser = authState.currentUser;
    try {
      const user = await getCurrentUser();
      if (authState.currentUser === previousUser) {
        authState.setCurrentUser(user);
      }
    } catch {
      // 載入失敗時保留目前的使用者資料。
    }
  }

  function syncTheme() {
    isLightMode = document.documentElement.classList.contains("scheme-light");
  }

  function toggleTheme() {
    const root = document.documentElement;

    isLightMode = !isLightMode;

    root.classList.toggle("scheme-light", isLightMode);
    root.classList.toggle("scheme-dark", !isLightMode);

    try {
      localStorage.setItem("theme", isLightMode ? "light" : "dark");
    } catch {
      // 儲存失敗時，仍保留本次頁面的主題設定。
    }
  }

  onMount(() => {
    void loadCurrentUser();
    syncTheme();

    const observer = new MutationObserver(syncTheme);

    observer.observe(document.documentElement, {
      attributes: true,
      attributeFilter: ["class"],
    });

    return () => observer.disconnect();
  });
</script>

<div class="space-y-2 border-t border-border pt-4">
  <div class="flex items-center gap-2">
    <a
      href="/profile"
      onclick={onNavigate}
      aria-current={isProfileActive ? "page" : undefined}
      class={[
        "flex h-11 min-w-0 flex-1 items-center gap-3",
        "rounded-control px-4 text-sm hover:no-underline",
        isProfileActive
          ? "bg-brand-soft text-link"
          : "text-content hover:bg-surface-hover",
      ]}
    >
      <Avator src={avatarUrl} name={username} size="sm" decorative />

      <span class="truncate">{username}</span>
    </a>

    <SignOutButton />
  </div>

  <button
    type="button"
    role="switch"
    aria-label="深色模式"
    aria-checked={!isLightMode}
    onclick={toggleTheme}
    class="ml-1.5 flex h-11 w-fit cursor-pointer items-center gap-[9px]
      rounded-control px-3 text-content-muted
      hover:bg-surface-muted
      focus-visible:outline-2 focus-visible:outline-link"
  >
    <svg
      aria-hidden="true"
      class={isLightMode ? "text-link" : ""}
      width="16"
      height="16"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      stroke-width="1.75"
      stroke-linecap="round"
    >
      <circle cx="12" cy="12" r="4" />
      <path
        d="M12 2v2m0 16v2M2 12h2m16 0h2M5 5l1.5 1.5m11 11L19 19M5 19l1.5-1.5m11-11L19 5"
      />
    </svg>

    <span
      aria-hidden="true"
      class={[
        "w-[38px] rounded-full p-0.5",
        isLightMode ? "bg-[#a3b3c9]" : "bg-brand",
      ]}
    >
      <span
        class={[
          "block size-4 rounded-full bg-white shadow-sm",
          "motion-safe:transition-transform motion-safe:duration-[180ms]",
          !isLightMode && "translate-x-[18px]",
        ]}
      ></span>
    </span>

    <svg
      aria-hidden="true"
      class={!isLightMode ? "text-link" : ""}
      width="16"
      height="16"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      stroke-width="1.75"
      stroke-linejoin="round"
    >
      <path d="M21 14A9 9 0 0 1 10 3a9 9 0 1 0 11 11Z" />
    </svg>
  </button>
</div>
