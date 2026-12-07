<script lang="ts">
  type Props = {
    isSubmitting?: boolean;
    label?: string;
    loadingLabel?: string;
    disabled?: boolean;
  };

  let {
    isSubmitting = false,
    label = "送出",
    loadingLabel = "處理中...",
    disabled = false,
  }: Props = $props();
</script>

<button
  type="submit"
  class="button button-primary w-full"
  disabled={disabled || isSubmitting}
  aria-busy={isSubmitting}
>
  {isSubmitting ? loadingLabel : label}
</button>
