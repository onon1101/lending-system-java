<script lang="ts">
  import type { Snippet } from "svelte";
  type Props = { for: string; children: Snippet; class?: string; required?: boolean };

  let { for: htmlFor, children, required = false, class: className = "" }: Props = $props();
</script>

<label for={htmlFor} class="form-label {className}">
  {@render children()}
  {#if required}<span class="ml-1 text-danger" aria-hidden="true">*</span>{/if}
</label>
