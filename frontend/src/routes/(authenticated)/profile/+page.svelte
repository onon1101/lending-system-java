<script lang="ts">
  import { trackContentLoading } from "$lib/shared/components/layout/content-loading.svelte";
  import BackLink from "$lib/shared/components/navigation/BackLink.svelte";
  import { onMount } from "svelte";
  import { getCurrentUser } from "$lib/features/users";
  import AvatarUpload from "$lib/features/users/components/AvatarUpload.svelte";
  import { authState } from "$lib/features/auth/state/auth-state.svelte";
  import {
    Alert,
    LoadingIndicator,
    PageContainer,
  } from "$lib/shared/components";
  import type { CurrentUser } from "$lib/features/users";
  let user = $state<CurrentUser | null>(null);
  let errorMessage = $state("");
  function handleAvatarUploaded(avatarUrl: string) {
    if (!user) return;
    user = { ...user, avatarUrl };
    authState.setCurrentUser(user);
  }
  onMount(async () => {
    try {
      user = await getCurrentUser();
    } catch {
      errorMessage = "無法取得目前使用者資料。";
    }
  });
  trackContentLoading(() => !user && !errorMessage);
</script>

<svelte:head>
  <title>個人資料 | Lending System</title>
</svelte:head>

<PageContainer>
  <BackLink href="/dashboard" label="返回總覽" class="mb-4" />
  <h1 class="mb-6 text-3xl font-bold">個人資料</h1>

  {#if errorMessage}
    <Alert message={errorMessage} />
  {:else if !user}
    <LoadingIndicator label="正在載入個人資料…" />
  {:else}
    <AvatarUpload
      avatarUrl={user.avatarUrl}
      username={user.username}
      onUploaded={handleAvatarUploaded}
    />
    <dl class="panel max-w-xl space-y-4 text-content">
      {#each [{ label: "帳號", value: user.username }, { label: "Email", value: user.email }, { label: "狀態", value: user.status }] as field (field.label)}
        <div>
          <dt class="text-sm text-content-muted">{field.label}</dt>
          <dd class="wrap-anywhere">{field.value}</dd>
        </div>
      {/each}
    </dl>
  {/if}
</PageContainer>
