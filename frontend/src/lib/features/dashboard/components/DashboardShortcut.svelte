<script lang="ts">
  import type { Snippet } from "svelte";

  type Props = {
    href: string;
    label: string;
    icon: Snippet;
  };

  let { href, label, icon }: Props = $props();
</script>

<a
  {href}
  class="panel flex flex-col gap-5 text-content
transition-colors hover:border-brand
hover:bg-surface-muted hover:no-underline"
>
  <span
    aria-hidden="true"
    class="grid size-11 place-items-center
    rounded-control bg-brand-soft text-link"
  >
    {@render icon()}
  </span>

  <span class="flex items-center justify-between gap-4">
    <span class="text-base font-semibold">{label}</span>

    <svg
      width="20"
      height="20"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      stroke-width="1.75"
      stroke-linecap="round"
      stroke-linejoin="round"
      aria-hidden="true"
      class="text-content-muted"
    >
      <path d="M7 17 17 7M7 7h10v10" />
    </svg>
  </span>
</a>
