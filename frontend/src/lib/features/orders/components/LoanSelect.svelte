<script lang="ts">
  import { FormLabel } from "$lib/shared/components";
  import AppIcon from "$lib/features/dashboard/components/AppIcon.svelte";
  import type { Snippet } from "svelte";

  type Props = {
    id: string;
    label: string;
    value: string;
    options: { id: string; name: string }[];
    badge: string;
    initial?: string;
    positive: boolean;
    disabled: boolean;
    more: boolean;
    fetching: boolean;
    onMore: () => Promise<void>;
    children?: Snippet;
  };
  let {
    id,
    label,
    value = $bindable(),
    options,
    badge,
    initial,
    positive,
    disabled,
    more,
    fetching,
    onMore,
    children,
  }: Props = $props();
</script>

<div>
  <div class="mb-2 flex items-center justify-between">
    <FormLabel for={id} class="mb-0">
      {label} <span class="text-link">*</span>
    </FormLabel>
    {@render children?.()}
  </div>
  <div class="relative min-w-0">
    <select
      {id}
      required
      bind:value
      disabled={disabled || !options.length}
      class={[
        "form-input min-h-14 w-full appearance-none truncate pl-14",
        value ? "pr-28" : "pr-10",
      ]}
    >
      <option disabled value="">請選擇{label}</option>
      {#each options as option (option.id)}
        <option value={option.id}>{option.name}</option>
      {/each}
    </select>
    <span
      aria-hidden="true"
      class={[
        "pointer-events-none absolute top-1/2 left-3 grid size-8 -translate-y-1/2 place-items-center text-sm font-semibold",
        initial
          ? "avatar-teal rounded-full"
          : "rounded-control bg-brand-soft text-link",
      ]}
    >
      {#if initial}
        {initial}
      {:else}
        <AppIcon name={id === "loan-borrower" ? "user" : "package"} size={18} />
      {/if}
    </span>
    {#if value}
      <span
        class={[
          "pointer-events-none absolute top-1/2 right-10 inline-flex -translate-y-1/2 items-center gap-1.5",
          "rounded-full px-2.5 py-1 text-xs font-medium whitespace-nowrap",
          positive
            ? "bg-success-soft text-success"
            : "bg-surface-hover text-content-muted",
        ]}
      >
        <span class="size-1.5 rounded-full bg-current"></span>{badge}
      </span>
    {/if}
    <svg
      aria-hidden="true"
      class="pointer-events-none absolute top-1/2 right-3 size-5 -translate-y-1/2 text-content-muted"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      stroke-width="1.8"
      stroke-linecap="round"
      stroke-linejoin="round"
    >
      <path d="m6 9 6 6 6-6" />
    </svg>
  </div>
  {#if more}
    <button
      type="button"
      disabled={disabled || fetching}
      onclick={onMore}
      class="mt-2 text-sm text-link hover:underline disabled:opacity-50"
    >
      載入更多{label}
    </button>
  {:else if !options.length}
    <p class="mt-2 text-sm text-content-muted">
      {id === "loan-borrower"
        ? "尚無借閱者，請先新增借閱者。"
        : "目前沒有可出借的物品。"}
    </p>
  {/if}
</div>
