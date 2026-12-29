<script lang="ts">
  import type { Snippet } from "svelte";
  import {
    adultContent,
    acknowledgeAdultContent,
  } from "$lib/infrastructure/storage/adult-content.svelte";

  let {
    isAdult = false,
    children,
    class: className = "",
  }: {
    isAdult?: boolean;
    children: Snippet;
    class?: string;
  } = $props();

  const blocked = $derived(isAdult && !adultContent.acknowledged);
</script>

<div
  class={`relative min-w-0 overflow-hidden ${className}`}
  data-adult-blocked={blocked}
>
  <div
    class="h-full w-full"
    class:blur-2xl={blocked}
    inert={blocked}
    aria-hidden={blocked}
  >
    {@render children()}
  </div>
  {#if blocked}
    <div
      class="pointer-events-none absolute inset-0 z-10 flex items-center justify-center bg-surface/60 p-3 text-center"
    >
      <p class="text-sm font-semibold text-content">18+ 成人內容</p>
    </div>
  {/if}
</div>
