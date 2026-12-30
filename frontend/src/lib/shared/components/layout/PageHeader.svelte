<script lang="ts">
  import type { Snippet } from "svelte";
  import BackLink from "../navigation/BackLink.svelte";

  type Props = {
    title: string;
    subtitle: string;
    backHref?: string;
    backLabel?: string;
    actions?: Snippet;
  };

  let {
    title,
    subtitle,
    backHref = "/dashboard",
    backLabel = "返回總覽",
    actions,
  }: Props = $props();
</script>

<header class="mb-6">
  <BackLink href={backHref} label={backLabel} class="mb-4" />

  <div
    class="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between"
  >
    <div class="min-w-0">
      <h1 class="text-2xl font-bold sm:text-3xl">{title}</h1>
      <p class="mt-2 text-sm text-content-muted">{subtitle}</p>
    </div>

    {#if actions}
      <div class="flex shrink-0 flex-wrap items-center gap-3">
        {@render actions()}
      </div>
    {/if}
  </div>
</header>
