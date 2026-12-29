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

<div class={`relative min-w-0 overflow-hidden ${className}`} data-adult-blocked={blocked}>
  <div class="h-full w-full" class:blur-2xl={blocked} inert={blocked} aria-hidden={blocked}>
    {@render children()}
  </div>
  {#if blocked}
    <div class="absolute inset-0 z-10 flex flex-col items-center justify-center gap-3 bg-surface/60 p-3 text-center">
      <p class="text-sm font-semibold text-content">18+ 成人內容</p>
      <button
        type="button"
        class="button button-primary max-w-full whitespace-normal text-sm"
        onclick={(event) => {
          event.preventDefault();
          event.stopPropagation();
          acknowledgeAdultContent();
        }}
      >
        我已知道這是成人內容
      </button>
    </div>
  {/if}
</div>
