<script lang="ts">
  import AdultContentGuard from "./AdultContentGuard.svelte";
  let {
    file = $bindable<File | null>(null),
    currentImageUrl = null,
    isAdult = false,
    disabled = false,
    fullWidth = false,
    viewportHeight = false,
  }: {
    file?: File | null;
    currentImageUrl?: string | null;
    isAdult?: boolean;
    disabled?: boolean;
    fullWidth?: boolean;
    viewportHeight?: boolean;
  } = $props();

  const allowedTypes = new Set(["image/jpeg", "image/png", "image/webp"]);
  const maxSize = 5 * 1024 * 1024;

  let previewUrl = $state<string | null>(null);
  let errorMessage = $state("");
  let failedUrl = $state<string | null>(null);

  const displayedUrl = $derived(previewUrl ?? currentImageUrl);

  $effect(() => {
    const selected = file;
    const url = selected ? URL.createObjectURL(selected) : null;

    previewUrl = url;

    return () => {
      if (url) URL.revokeObjectURL(url);
    };
  });

  function selectFile(event: Event) {
    const input = event.currentTarget as HTMLInputElement;
    const selected = input.files?.[0];
    input.value = "";

    if (!selected) return;

    errorMessage = "";

    if (!allowedTypes.has(selected.type)) {
      errorMessage = "請選擇 JPG、PNG 或 WebP 封面。";
      return;
    }

    if (selected.size === 0 || selected.size > maxSize) {
      errorMessage = "封面不可為空，且大小不得超過 5 MB。";
      return;
    }

    file = selected;
  }
</script>

<div class="space-y-3">
  <p class="font-medium">物品封面</p>

  <div
    class={`flex aspect-[4/3] w-full items-center justify-center
    overflow-hidden rounded-xl border border-border bg-surface-muted ${
      viewportHeight ? "lg:aspect-auto lg:h-[max(8rem,calc(100dvh-23rem))]" : ""
    }`}
    class:max-w-lg={!fullWidth}
  >
    {#if displayedUrl && failedUrl !== displayedUrl}
      {#key displayedUrl}
        <AdultContentGuard {isAdult} class="h-full w-full">
        <img
          src={displayedUrl}
          alt="物品封面預覽"
          class="h-full w-full object-contain"
          onerror={() => {
            failedUrl = displayedUrl;
          }}
        />
        </AdultContentGuard>
      {/key}
    {:else}
      <span class="text-sm text-content-muted">
        {displayedUrl ? "封面無法顯示" : "尚未選擇封面"}
      </span>
    {/if}
  </div>

  <label
    class="button button-secondary cursor-pointer
    focus-within:outline-2 focus-within:outline-offset-2 focus-within:outline-link"
    class:opacity-50={disabled}
    class:cursor-not-allowed={disabled}
  >
    {currentImageUrl ? "選擇新封面" : "選擇封面"}
    <input
      type="file"
      accept="image/jpeg,image/png,image/webp"
      class="sr-only"
      {disabled}
      onchange={selectFile}
    />
  </label>

  {#if file}
    <div class="flex items-center gap-3 text-sm">
      <span class="break-all text-content">{file.name}</span>
      <button
        type="button"
        class="shrink-0 text-link hover:underline disabled:cursor-not-allowed disabled:opacity-50"
        {disabled}
        onclick={() => {
          file = null;
          errorMessage = "";
        }}
      >
        取消選取
      </button>
    </div>
  {/if}

  <p class="text-sm text-content-muted">
    支援 JPG、PNG、WebP，最大 5 MB。選取後可先預覽。
  </p>

  {#if errorMessage}
    <p role="alert" class="text-sm text-danger">{errorMessage}</p>
  {/if}
</div>
