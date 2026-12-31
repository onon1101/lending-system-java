<script lang="ts">
  import AppIcon from "$lib/features/dashboard/components/AppIcon.svelte";

  type Props = {
    message: string;
    type?: "error" | "success" | "info";
  };

  let { message, type = "error" }: Props = $props();
</script>

<div
  class="flex items-center alert alert-{type}"
  role={type === "error" ? "alert" : "status"}
>
  <span class="me-2 shrink-0">
    <AppIcon name="info" size={16} />
  </span>

  {message}
</div>
