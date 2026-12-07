<script lang="ts">
  import { goto } from "$app/navigation";
  import { page } from "$app/state";

  import { ApiError } from "$lib/infrastructure/http/api-error";
  import { storeTokens } from "$lib/infrastructure/storage/token-storage";

  import FormLabel from "$lib/shared/components/forms/FormLabel.svelte";
  import FormInput from "$lib/shared/components/forms/FormInput.svelte";
  import PasswordInput from "$lib/shared/components/forms/PasswordInput.svelte";
  import SubmitButton from "$lib/shared/components/forms/SubmitButton.svelte";
  import FormMessage from "$lib/shared/components/feedback/FormMessage.svelte";

  import { login } from "../api/login";
  import { validateLogin } from "../schemas/login.schema";
  import { getAuthErrorMessage } from "../utils/auth-error-messages";

  let username = $state("");
  let password = $state("");
  let isSubmitting = $state(false);
  let errorMessage = $state("");
  let credentialsInvalid = $state(false);

  async function handleSubmit(event: SubmitEvent) {
    event.preventDefault();

    if (isSubmitting) return;

    errorMessage = "";

    const body = {
      username: username.trim(),
      password,
    };

    const validationError = validateLogin(body);

    if (validationError) {
      errorMessage = validationError;
      return;
    }

    isSubmitting = true;

    try {
      const result = await login(body);

      storeTokens(result);
      password = "";

      const borrowItem = page.url.searchParams.get("borrowItem");

      await goto(
        borrowItem
          ? `/public-items/${encodeURIComponent(borrowItem)}/borrow`
          : "/dashboard",
      );
    } catch (error) {
      errorMessage =
        error instanceof ApiError
          ? getAuthErrorMessage(error.errorCode)
          : "目前無法登入，請稍後再試。";
    } finally {
      isSubmitting = false;
    }
  }
</script>

<form
  onsubmit={handleSubmit}
  aria-label="登入表單"
  aria-busy={isSubmitting}
  aria-describedby={errorMessage ? "login-error" : undefined}
>
  <div class="space-y-5">
    <div>
      <FormLabel for="login-username">帳號</FormLabel>

      <FormInput
        id="login-username"
        name="username"
        bind:value={username}
        autocomplete="username"
        autocapitalize="none"
        spellcheck={false}
        maxlength={50}
        placeholder="請輸入帳號"
        required
        disabled={isSubmitting}
        aria-invalid={credentialsInvalid ? "true" : undefined}
      />
    </div>

    <div>
      <div class="mb-2 flex items-center justify-between gap-3">
        <FormLabel for="login-password" class="mb-0">密碼</FormLabel>
      </div>

      <PasswordInput
        id="login-password"
        name="password"
        bind:value={password}
        autocomplete="current-password"
        maxlength={100}
        placeholder="請輸入密碼"
        required
        disabled={isSubmitting}
        aria-describedby={errorMessage ? "login-error" : undefined}
        aria-invalid={credentialsInvalid ? "true" : undefined}
      />

      <div
        id="login-error"
        class="mt-1 flex min-h-6 items-start gap-2 text-sm text-danger"
        aria-live="polite"
        aria-atomic="true"
      >
        {#if errorMessage}
          <span
            aria-hidden="true"
            class="mt-0.5 inline-flex size-4 shrink-0 items-center
        justify-center rounded-full bg-danger text-xs
        font-semibold text-surface"
          >
            !
          </span>

          <span class="min-w-0 wrap-break-word">
            {errorMessage}
          </span>
        {/if}
      </div>

      <a
        href="/forgot-password"
        class="inline-flex min-h-11 items-center text-sm"
      >
        忘記密碼
      </a>

      <div class="mt-5">
        <SubmitButton {isSubmitting} label="登入" loadingLabel="登入中…" />
      </div>
    </div>
  </div>
</form>

<nav aria-label="其他帳號操作" class="mt-6">
  <p class="flex flex-wrap justify-center gap-2 text-sm">
    <span class="text-content-muted"> 尚未有帳號？ </span>

    <a href="/register" class="font-medium"> 建立帳號 </a>
  </p>

  <div class="mt-6 border-t border-border pt-4">
    <a href="/public-items" class="button button-ghost w-full">
      瀏覽可借用物品
    </a>
  </div>
</nav>
