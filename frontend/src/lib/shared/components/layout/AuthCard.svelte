<script lang="ts">
  import type { Snippet } from "svelte";

  type Props = { title: string; description: string; children: Snippet };

  let { title, description, children }: Props = $props();
</script>

<section class="panel w-full max-w-[410px]" aria-label={title}>
  <header class="mb-7">
    <h1 class="text-[1.75rem]">
      {title}
    </h1>

    {#if description}
      <p class="mt-2 text-sm text-content-muted">
        {description}
      </p>
    {/if}
  </header>

  {@render children()}
</section>
