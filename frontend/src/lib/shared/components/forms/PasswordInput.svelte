<script lang="ts">
  import type { HTMLInputAttributes } from "svelte/elements";
  import FormInput from "./FormInput.svelte";

  type Props = Omit<HTMLInputAttributes, "type" | "value" | "class"> & {
    value?: string;
    class?: string;
  };

  let {
    value = $bindable(""),
    disabled = false,
    class: className = "",
    ...attributes
  }: Props = $props();

  let visible = $state(false);
</script>

<div class="relative {className}">
  <FormInput
    {...attributes}
    bind:value
    type={visible ? "text" : "password"}
    {disabled}
    hasTrailingAction
  />

  <button
    type="button"
    class="
  absolute inset-y-0 right-1 my-1 min-w-14
  rounded-control px-3 text-xs font-medium text-link
  hover:bg-brand-soft disabled:cursor-not-allowed
  disabled:opacity-50"
    {disabled}
    aria-label={visible ? "隱藏密碼" : "顯示密碼"}
    aria-pressed={visible}
    onclick={() => (visible = !visible)}
  >
    {visible ? "隱藏" : "顯示"}
  </button>
</div>
