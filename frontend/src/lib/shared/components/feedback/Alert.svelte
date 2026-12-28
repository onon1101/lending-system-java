<script lang="ts">
  type Props = {
    message: string;
    type?: "error" | "success" | "info";
  };

  let { message, type = "error" }: Props = $props();
</script>

<div class="alert alert-{type}" role={type === "error" ? "alert" : "status"}>
  {message}
</div>
