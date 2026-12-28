<script lang="ts">
  import BackLink from "$lib/shared/components/navigation/BackLink.svelte";
  import RegistrationSuccessNotice from "$lib/features/users/components/RegistrationSuccessNotice.svelte";
  import { AuthCard } from "$lib/shared/components";
</script>

<svelte:head>
  <title>註冊成功 | Lending System</title>
</svelte:head>

<AuthCard title="註冊成功" description="請至信箱完成 Email 驗證">
  <BackLink href="/login" label="返回登入" class="mb-4" />

  <div class="flex flex-col gap-3 text-center">
    <RegistrationSuccessNotice />

    <a href="/login" class="button button-primary w-full"> 前往登入 </a>

    <a href="/resend-verification" class="self-center py-2 text-sm">
      沒有收到信件？重新寄送驗證信
    </a>
  </div>
</AuthCard>
