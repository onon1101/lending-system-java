<script lang="ts">
  let { message = "目前沒有資料" }: { message?: string } = $props();
</script>

<p
  class="rounded-xl border border-dashed border-border p-8 text-center text-content-muted"
>
  {message}
</p>
