<script lang="ts">
  let { label = "載入中..." }: { label?: string } = $props();
</script>

<p class="text-sm text-content-muted" role="status">{label}</p>
