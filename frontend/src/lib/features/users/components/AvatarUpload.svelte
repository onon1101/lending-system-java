<script lang="ts">
  import { onDestroy } from "svelte";
  import { uploadAvatar } from "../api/upload-avatar";
  import { ApiError } from "$lib/infrastructure/http";
  import Avator from "$lib/shared/components/display/Avator.svelte";
  import Alert from "$lib/shared/components/feedback/Alert.svelte";
  import SubmitButton from "$lib/shared/components/forms/SubmitButton.svelte";

  type Props = {
    avatarUrl: string | null;
    username: string;
    onUploaded: (url: string) => void;
  };

  let { avatarUrl, username, onUploaded }: Props = $props();
  let input: HTMLInputElement;
  let file = $state<File | null>(null);
  let previewUrl = $state("");
  let uploading = $state(false);
  let errorMessage = $state("");
  let successMessage = $state("");

  const allowedTypes = ["image/jpeg", "image/png", "image/webp"];
  const maxBytes = 5 * 1024 * 1024;

  function clearSelection() {
    if (previewUrl) URL.revokeObjectURL(previewUrl);
    previewUrl = "";
    file = null;
    if (input) input.value = "";
  }

  onDestroy(clearSelection);

  function selectFile(event: Event) {
    if (uploading) return;
    const selected = (event.currentTarget as HTMLInputElement).files?.[0];
    if (!selected) return;

    clearSelection();
    errorMessage = "";
    successMessage = "";

    if (!allowedTypes.includes(selected.type)) {
      errorMessage = "請選擇 JPEG、PNG 或 WebP 圖片。";
      return;
    }

    if (selected.size === 0 || selected.size > maxBytes) {
      errorMessage = "請選擇大小介於 1 byte 至 5 MB 的圖片。";
      return;
    }

    file = selected;
    previewUrl = URL.createObjectURL(selected);
  }

  function getErrorMessage(error: unknown): string {
    if (error instanceof ApiError) {
      switch (error.errorCode) {
        case "User.InvalidAvatar":
          return "圖片格式無效，請重新選擇。";
        case "User.AvatarTooLarge":
          return "圖片不能超過 5 MB。";
        case "User.AvatarUpdateConflict":
          return "頭像已被更新，請重新嘗試。";
        case "User.AvatarConversionFailed":
          return "圖片處理暫時失敗，請稍後再試。";
        case "User.NotFound":
          return "找不到使用者，請重新登入。";
      }
      if (error.status === 413) return "圖片不能超過 5 MB。";
    }
    return "頭像上傳失敗，請稍後再試。";
  }

  async function submit(event: SubmitEvent) {
    event.preventDefault();
    if (!file || uploading) return;

    uploading = true;
    errorMessage = "";
    successMessage = "";

    try {
      const result = await uploadAvatar(file);
      onUploaded(result.avatarUrl);
      clearSelection();
      successMessage = "頭像已更新。";
    } catch (error) {
      errorMessage = getErrorMessage(error);
    } finally {
      uploading = false;
    }
  }
</script>

<form
  onsubmit={submit}
  aria-busy={uploading}
  class="panel mb-6 max-w-xl space-y-4"
>
  <h2 class="text-lg font-semibold">使用者頭像</h2>

  <div class="flex items-center gap-4">
    <Avator src={previewUrl || avatarUrl} name={username} size="lg" />
    <div class="min-w-0 flex-1 space-y-2">
      <label for="avatar-file" class="block text-sm font-medium">選擇頭像</label>
      <input
        bind:this={input}
        id="avatar-file"
        type="file"
        accept="image/jpeg,image/png,image/webp"
        onchange={selectFile}
        disabled={uploading}
        aria-describedby="avatar-help"
        class="block w-full text-sm"
      />
      <p id="avatar-help" class="text-sm text-content-muted">
        JPEG、PNG、WebP，最大 5 MB。上傳後自動轉為 512 × 512 WebP。
      </p>
    </div>
  </div>

  {#if errorMessage}
    <Alert message={errorMessage} />
  {/if}
  {#if successMessage}
    <Alert message={successMessage} type="success" />
  {/if}

  <SubmitButton
    label="上傳頭像"
    loadingLabel="正在上傳…"
    isSubmitting={uploading}
    disabled={!file}
  />
</form>
