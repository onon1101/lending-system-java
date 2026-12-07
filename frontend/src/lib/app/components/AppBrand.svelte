<script lang="ts">
  type Props = {
    onclick?: () => void;
  };

  let { onclick }: Props = $props();
</script>

<a
  href="/dashboard"
  {onclick}
  class="inline-flex min-h-11 items-center gap-3
    rounded-control text-content hover:no-underline"
>
  <span
    aria-hidden="true"
    class="grid size-9 shrink-0 place-items-center
      rounded-control bg-brand text-sm font-semibold text-on-brand"
  >
    LS
  </span>

  <span class="text-sm font-semibold">物品借用系統</span>
</a>
