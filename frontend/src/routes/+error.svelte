<script lang="ts">
  import { page } from "$app/state";
</script>

<svelte:head>
  <title>發生錯誤 | Lending System</title>
</svelte:head>

<main
  class="grid min-h-screen place-items-center bg-page p-6 text-center text-content"
>
  <div class="min-w-0 max-w-xl">
    <p class="text-5xl font-bold text-link">{page.status}</p>
    <h1 class="mt-4 text-2xl font-semibold">頁面無法顯示</h1>
    <p class="mt-2 wrap-anywhere text-content-muted">
      {page.error?.message ?? "發生未預期錯誤"}
    </p>
    <a href="/" class="button button-primary mt-6">返回首頁</a>
  </div>
</main>
