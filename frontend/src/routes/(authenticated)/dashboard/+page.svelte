<script lang="ts">import { PageContainer } from '$lib/shared/components';</script>

<svelte:head><title>首頁 | Lending System</title></svelte:head>

<PageContainer>
  <h1 class="text-3xl font-bold">首頁</h1>
  <p class="mt-3 text-slate-400">歡迎使用 Lending System。</p>
  <div class="mt-8 grid gap-4 sm:grid-cols-2">
    <a href="/items/create" class="rounded-2xl border border-white/10 bg-white/5 p-6 hover:bg-white/10">
      <h2 class="font-semibold">建立物品</h2>
      <p class="mt-2 text-sm text-slate-400">新增可供管理或借用的物品。</p>
    </a>
    <a href="/orders" class="rounded-2xl border border-white/10 bg-white/5 p-6 hover:bg-white/10">
      <h2 class="font-semibold">借閱管理</h2>
      <p class="mt-2 text-sm text-slate-400">查看借入與借出紀錄，處理申請及歸還。</p>
    </a>
    <a href="/profile" class="rounded-2xl border border-white/10 bg-white/5 p-6 hover:bg-white/10">
      <h2 class="font-semibold">個人資料</h2>
      <p class="mt-2 text-sm text-slate-400">查看目前登入帳號。</p>
    </a>
  </div>
</PageContainer>
