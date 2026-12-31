<script lang="ts">
  import { onDestroy } from "svelte";
  import { FormInput, FormLabel, SubmitButton } from "$lib/shared/components";
  import AlertList from "$lib/shared/components/feedback/AlertList.svelte";
  import Toast from "$lib/shared/components/feedback/Toast.svelte";
  import PasswordInput from "$lib/shared/components/forms/PasswordInput.svelte";
  import { createRegistrationForm } from "./registration-form.svelte";

  const form = createRegistrationForm();

  onDestroy(form.dispose);
</script>

{#if form.errorMessage}
  <Toast
    message={form.errorMessage}
    type="error"
    duration={5000}
    onDismiss={() => (form.errorMessage = "")}
  />
{:else if form.message}
  <Toast
    title="註冊成功"
    message={form.message}
    type="success"
    duration={3000}
    onDismiss={() => (form.message = "")}
  />
{/if}

<form class="space-y-5" onsubmit={form.submit}>
  <div>
    <FormLabel for="username">帳號</FormLabel>
    <FormInput
      id="username"
      bind:value={form.username}
      maxlength={50}
      autocomplete="username"
      aria-required="true"
    />
  </div>

  <div>
    <FormLabel for="email">Email</FormLabel>
    <FormInput
      id="email"
      type="text"
      inputmode="email"
      bind:value={form.email}
      autocomplete="email"
      aria-required="true"
    />
  </div>

  <div class="space-y-2">
    <FormLabel for="password">密碼</FormLabel>
    <PasswordInput
      id="password"
      bind:value={form.password}
      autocomplete="new-password"
      aria-required="true"
      aria-describedby="password-rules"
      aria-invalid={form.password.length > 0 && !form.isPasswordValid}
      disabled={form.isSubmitting}
    />

    <div id="password-rules">
      <AlertList
        message={form.isPasswordValid
          ? "密碼已符合所有規則"
          : "密碼需符合以下規則："}
        type={form.isPasswordValid ? "success" : "info"}
      >
        {#if !form.isPasswordValid}
          <ul class="mt-2 list-disc space-y-1 ps-5">
            {#each form.remainingPasswordRules as rule (rule.message)}
              <li>{rule.message}</li>
            {/each}
          </ul>
        {/if}
      </AlertList>
    </div>
  </div>

  <SubmitButton isSubmitting={form.isSubmitting} label="建立帳號" />
</form>
