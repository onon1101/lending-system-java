<script lang="ts">
  import LoginForm from "$lib/features/auth/components/LoginForm.svelte";
  import AuthCard from "$lib/shared/components/layout/AuthCard.svelte";
</script>

<svelte:head>
  <title>登入 | 物品借用系統</title>
  <meta name="description" content="登入以管理物品與借用紀錄" />
</svelte:head>

<AuthCard title="登入" description="管理物品與借用紀錄">
  <LoginForm />
</AuthCard>
