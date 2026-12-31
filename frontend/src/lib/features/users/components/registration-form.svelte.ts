// registration-form.svelte.ts
import {goto} from '$app/navigation';
import {ApiError} from '$lib/infrastructure/http/api-error';
import {registerUser} from '../api/register-user';
import {getRegisterErrorMessage} from '../utils/register-error-message';

export function createRegistrationForm() {
  let username = $state('');
  let email = $state('');
  let password = $state('');
  let isSubmitting = $state(false);
  let message = $state('');
  let errorMessage = $state('');

  let redirectTimer: ReturnType<typeof setTimeout>|undefined;

  let passwordRules = $derived([
    {
      message: '長度介於 10 到 100 個字元',
      valid: password.length >= 10 && password.length <= 100,
    },
    {
      message: '至少包含一個小寫英文字母',
      valid: /[a-z]/.test(password),
    },
    {
      message: '至少包含一個特殊字元：! @ # ?',
      valid: /[!@#?]/.test(password),
    },
  ]);

  let remainingPasswordRules = $derived(
      passwordRules.filter((rule) => !rule.valid),
  );

  let isPasswordValid = $derived(remainingPasswordRules.length === 0);

  function validateRegistration(): string|null {
    const normalizedUsername = username.trim();
    const normalizedEmail = email.trim();

    if (!normalizedUsername || !normalizedEmail || !password) {
      return '請完整填寫註冊資料。';
    }

    if (normalizedUsername.length > 50) {
      return '帳號不可超過 50 個字元。';
    }

    if (normalizedEmail.length > 255) {
      return 'Email 不可超過 255 個字元。';
    }

    if (!normalizedEmail.includes('@')) {
      return 'Email 格式不正確。';
    }

    if (!isPasswordValid) {
      return '密碼尚未符合所有規則，請查看密碼欄位下方的提示。';
    }

    return null;
  }

  async function submit(event: SubmitEvent) {
    event.preventDefault();

    if (isSubmitting) return;

    message = '';
    errorMessage = '';

    const validationError = validateRegistration();

    if (validationError) {
      errorMessage = validationError;
      return;
    }

    isSubmitting = true;

    try {
      await registerUser({
        username: username.trim(),
        email: email.trim(),
        password,
      });

      password = '';
      message = '帳號建立成功！驗證信已寄出，請先完成 Email 驗證再登入。';

      dispose();
      redirectTimer = setTimeout(
          () => goto('/login', {replaceState: true}),
          2000,
      );
    } catch (error) {
      errorMessage = error instanceof ApiError ?
          getRegisterErrorMessage(error.errorCode) :
          '目前無法連線至註冊服務。';
    } finally {
      isSubmitting = false;
    }
  }

  function dispose() {
    if (redirectTimer !== undefined) {
      clearTimeout(redirectTimer);
      redirectTimer = undefined;
    }
  }

  return {
    get username() {
      return username;
    },
    set username(value: string) {
      username = value;
    },

    get email() {
      return email;
    },
    set email(value: string) {
      email = value;
    },

    get password() {
      return password;
    },
    set password(value: string) {
      password = value;
    },

    get isSubmitting() {
      return isSubmitting;
    },

    get message() {
      return message;
    },
    set message(value: string) {
      message = value;
    },

    get errorMessage() {
      return errorMessage;
    },
    set errorMessage(value: string) {
      errorMessage = value;
    },

    get remainingPasswordRules() {
      return remainingPasswordRules;
    },

    get isPasswordValid() {
      return isPasswordValid;
    },

    submit,
    dispose,
  };
}
