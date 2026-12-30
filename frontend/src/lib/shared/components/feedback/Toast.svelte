<script lang="ts">
  import { onMount } from "svelte";
  import { overlay } from "$lib/shared/transitions/overlay";

  type ToastType = "error" | "success" | "info";

  type Props = {
    message: string;
    title?: string;
    type?: ToastType;
    duration?: number;
    onDismiss?: () => void;
  };

  let {
    message,
    title,
    type = "error",
    duration = 5000,
    onDismiss = () => {},
  }: Props = $props();

  const titles: Record<ToastType, string> = {
    error: "註冊失敗",
    success: "操作成功",
    info: "系統通知",
  };

  onMount(() => {
    if (duration <= 0) {
      return;
    }

    const timerId = window.setTimeout(() => {
      onDismiss();
    }, duration);

    return () => {
      window.clearTimeout(timerId);
    };
  });

  function portal(node: HTMLElement) {
    document.body.appendChild(node);

    return {
      destroy() {
        node.remove();
      },
    };
  }
</script>

<div
  use:portal
  class="overlay-toast fixed right-4 bottom-4 left-4 z-50 sm:left-auto sm:w-full sm:max-w-sm"
  role={type === "error" ? "alert" : "status"}
  aria-live={type === "error" ? "assertive" : "polite"}
  transition:overlay={{ variant: "toast" }}
>
  <div class="toast-panel alert-{type}">
    <div class="min-w-0 flex-1">
      <p class="text-sm font-semibold">{title ?? titles[type]}</p>
      <p class="mt-1 wrap-break-word text-sm text-content">{message}</p>
    </div>

    <button
      type="button"
      class="toast-dismiss"
      aria-label="關閉通知"
      onclick={onDismiss}
    >
      ×
    </button>
  </div>
</div>
