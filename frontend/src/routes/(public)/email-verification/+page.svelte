<script lang="ts">
  import BackLink from "$lib/shared/components/navigation/BackLink.svelte";
  import { page } from "$app/state";
  import ConfirmEmailView from "$lib/features/auth/components/ConfirmEmailView.svelte";
  import { AuthCard } from "$lib/shared/components";
  const token = $derived(page.url.searchParams.get("token") ?? "");
</script>

<svelte:head><title>Email 驗證 | Lending System</title></svelte:head>

<AuthCard title="Email 驗證" description="確認註冊時使用的電子郵件地址">
  <BackLink href="/login" label="返回登入" class="mb-4" />
  <ConfirmEmailView {token} />
</AuthCard>
