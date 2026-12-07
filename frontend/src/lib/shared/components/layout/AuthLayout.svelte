<script lang="ts">
  import type { Snippet } from "svelte";
  import AuthBrand from "./AuthBrand.svelte";

  type Props = {
    children: Snippet;
  };

  let { children }: Props = $props();
</script>

<div class="flex min-h-dvh flex-col bg-page text-content">
  <header class="px-5 py-5 sm:px-8 sm:py-6">
    <AuthBrand />
  </header>

  <main
    class="flex flex-1 items-start justify-center
  px-4 pt-5 pb-12 sm:px-6 sm:pt-8"
  >
    {@render children()}
  </main>
</div>
