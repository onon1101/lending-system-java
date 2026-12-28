<script lang="ts">
  type Props = {
    label: string;
    page: number;
    hasNext: boolean;
    loading: boolean;
    onPageChange: (page: number) => void;
  };

  let { label, page, hasNext, loading, onPageChange }: Props = $props();
</script>

<nav aria-label={label} class="mt-6 flex items-center justify-center gap-4">
  <button
    type="button"
    class="button button-secondary"
    disabled={loading || page === 0}
    onclick={() => onPageChange(page - 1)}
  >
    上一頁
  </button>

  <span
    class="text-sm text-content-muted"
    aria-live="polite"
    aria-atomic="true"
  >
    第 {page + 1} 頁
  </span>

  <button
    type="button"
    class="button button-secondary"
    disabled={loading || !hasNext}
    onclick={() => onPageChange(page + 1)}
  >
    下一頁
  </button>
</nav>
