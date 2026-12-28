<script lang="ts">
  import { RegistrationForm } from "$lib/features/users";
  import { AuthCard, BackLink } from "$lib/shared/components";
</script>

<svelte:head><title>註冊 | Lending System</title></svelte:head>
<AuthCard title="建立帳號" description="填寫資料以註冊 Lending System">
  <BackLink href="/login" label="返回登入" class="mb-4" />
  <RegistrationForm />
</AuthCard>
