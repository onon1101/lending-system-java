<script lang="ts">
  type Props = {
    id?: string;
    message: string;
    variant?: "block" | "inline";
  };

  let { id, message, variant = "block" }: Props = $props();
</script>

{#if variant === "inline"}
  <div {id} class="form-message-inline" aria-live="polite" aria-atomic="true">
    {#if message}
      <span class="form-message-icon" aria-hidden="true">!</span>
      <span class="min-w-0 wrap-break-word">{message}</span>
    {/if}
  </div>
{:else}
  <div
    {id}
    role="alert"
    class="rounded-control bg-danger-soft px-4 py-3 text-sm text-danger"
  >
    {message}
  </div>
{/if}
