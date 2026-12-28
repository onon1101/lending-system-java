<script lang="ts">
  import BackLink from "$lib/shared/components/navigation/BackLink.svelte";import ForgotPasswordForm from '$lib/features/auth/components/ForgotPasswordForm.svelte'; import { AuthCard } from '$lib/shared/components';</script>
<svelte:head><title>忘記密碼 | Lending System</title></svelte:head><AuthCard title="忘記密碼" description="輸入註冊 Email，我們會寄送重設連結">
  <BackLink href="/login" label="返回登入" class="mb-4" /><ForgotPasswordForm /></AuthCard>
