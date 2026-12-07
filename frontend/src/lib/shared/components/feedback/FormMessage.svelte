<script lang="ts">
  type Props = {
    id?: string;
    message: string;
  };

  let { id, message }: Props = $props();
</script>

<div
  {id}
  role="alert"
  class="rounded-control bg-danger-soft px-4 py-3 text-sm text-danger"
>
  {message}
</div>
