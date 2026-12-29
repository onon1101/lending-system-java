<script lang="ts">
  import { page } from "$app/state";
  import AppIcon from "$lib/features/dashboard/components/AppIcon.svelte";
  import { onMount } from "svelte";
  import SignOutButton from "./SignOutButton.svelte";
  import { getCurrentUser } from "$lib/features/users";

  let username = $state("我的帳號");

  onMount(() => {
    void getCurrentUser()
      .then((user) => {
        username = user.username;
      })
      .catch(() => {
        username = "我的帳號";
      });
  });

  type Props = {
    onNavigate?: () => void;
  };

  let { onNavigate }: Props = $props();

  let active = $derived(
    page.url.pathname === "/profile" ||
      page.url.pathname.startsWith("/profile/"),
  );
  let light = $state(false);

  onMount(() => {
    const root = document.documentElement;
    const syncTheme = () => {
      light = root.classList.contains("scheme-light");
    };
    syncTheme();
    const observer = new MutationObserver(syncTheme);
    observer.observe(root, { attributes: true, attributeFilter: ["class"] });
    return () => observer.disconnect();
  });

  function setTheme(useLight: boolean) {
    light = useLight;
    document.documentElement.classList.toggle("scheme-light", light);
    document.documentElement.classList.toggle("scheme-dark", !light);
    try {
      localStorage.setItem("theme", light ? "light" : "dark");
    } catch {}
  }
</script>

<div class="space-y-2 border-t border-border pt-4">
  <div class="flex items-center gap-2">
    <a
      href="/profile"
      onclick={onNavigate}
      aria-current={active ? "page" : undefined}
      class={[
        "flex min-h-11 min-w-0 flex-1 items-center gap-3",
        "rounded-control px-4 py-3 text-sm hover:no-underline",
        active
          ? "bg-brand-soft text-link"
          : "text-content hover:bg-surface-hover",
      ]}
    >
      <span
        class="grid size-9 shrink-0 place-items-center
          rounded-full bg-brand-soft text-link"
      >
        <AppIcon name="user" />
      </span>
      <span class="truncate">{username}</span>
    </a>

    <SignOutButton />
  </div>

  <button
    type="button"
    role="switch"
    aria-label="深色模式"
    aria-checked={!light}
    onclick={() => setTheme(!light)}
    class="ml-1.5 flex h-11 w-fit cursor-pointer items-center gap-[9px] rounded-control px-3
      text-content-muted hover:bg-surface-muted focus-visible:outline-2 focus-visible:outline-link"
  >
    <svg
      aria-hidden="true"
      class={light ? "text-link" : ""}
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
      class="w-[38px] rounded-full p-0.5 {light ? 'bg-[#a3b3c9]' : 'bg-brand'}"
    >
      <span
        class="block size-4 rounded-full bg-white shadow-sm motion-safe:transition-transform motion-safe:duration-[180ms] {light
          ? ''
          : 'translate-x-[18px]'}"
      ></span>
    </span>
    <svg
      aria-hidden="true"
      class={!light ? "text-link" : ""}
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
