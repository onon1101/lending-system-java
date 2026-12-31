<!--

@example
  <AlertList message="請確保帳號密碼符合以下條件：" type="info">
    <ul class="mt-2 space-y-1 ps-5 list-outside list-disc">
      <li>長度介於 10 至 100 個字元</li>
      <li>至少包含一個小寫英文字母</li>
      <li>至少包含一個特殊字元，例如 ! @ # ?</li>
    </ul>
  </AlertList>
-->
<script lang="ts">
  import AppIcon from "$lib/features/dashboard/components/AppIcon.svelte";
  import type { Snippet } from "svelte";

  type AlertType = "error" | "success" | "info";

  type Props = {
    message: string;
    children?: Snippet;
    type?: AlertType;
  };

  let { message, children, type = "info" }: Props = $props();

  const alertClasses: Record<AlertType, string> = {
    error: "alert-error",
    success: "alert-success",
    info: "alert-info",
  };
</script>

<div
  class={`alert flex items-start gap-2 ${alertClasses[type]}`}
  role={type === "error" ? "alert" : "status"}
>
  <span class="mt-0.5 shrink-0">
    <AppIcon name="info" size={16} />
  </span>

  <div class="min-w-0 flex-1 wrap-anywhere">
    <p>{message}</p>
    {@render children?.()}
  </div>
</div>
