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
</script>

<div class="space-y-2 border-t border-border pt-4">
  <a
    href="/profile"
    onclick={onNavigate}
    aria-current={active ? "page" : undefined}
    class={[
      "flex min-h-11 items-center gap-3",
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

    {username}
  </a>

  <SignOutButton />
</div>
