<script lang="ts">
  import { onMount } from "svelte";
  import { modal } from "$lib/shared/actions/modal";
  import { overlay } from "$lib/shared/transitions/overlay";
  import { FormInput, FormLabel, SubmitButton } from "$lib/shared/components";
  import FormMessage from "$lib/shared/components/feedback/FormMessage.svelte";
  import type { BorrowerDialog } from "../borrowers-page.svelte";

  type Props = {
    action: BorrowerDialog;
    submitting: boolean;
    error: string;
    onSubmit: (value: string) => Promise<void>;
    onClose: () => void;
  };
  let { action, submitting, error, onSubmit, onClose }: Props = $props();

  const titles = { create: "新增借閱者", edit: "編輯借閱者", link: "關聯系統帳號" };
  const labels = { create: "確認新增", edit: "儲存變更", link: "確認關聯" };
  let value = $state("");
  const linking = $derived(action.type === "link");
  const disabled = $derived(!value.trim() ||
    (action.type === "edit" && value.trim() === action.borrower.displayName));

  onMount(() => {
    if (action.type === "edit") value = action.borrower.displayName;
  });
</script>

<dialog use:modal transition:overlay aria-labelledby="borrower-title"
  class="overlay-dialog m-auto w-[calc(100%_-_2rem)] max-w-md rounded-panel border border-border
    bg-surface p-6 text-content shadow-panel backdrop:bg-slate-950/50"
  oncancel={(event) => { event.preventDefault(); onClose(); }}>
  <form class="space-y-5" onsubmit={(event) => {
    event.preventDefault();
    if (!disabled) void onSubmit(value);
  }}>
    <h2 id="borrower-title" class="text-xl font-bold">{titles[action.type]}</h2>
    {#if action.type === "link"}
      <p class="wrap-anywhere text-sm">借閱者：{action.borrower.displayName}</p>
    {/if}
    <div>
      <FormLabel for="borrower-value">{linking ? "使用者識別碼" : "借閱者名稱"}</FormLabel>
      <FormInput id="borrower-value" type="text" required autocomplete="off"
        bind:value disabled={submitting} maxlength={linking ? undefined : 100}
        placeholder={linking ? "請輸入使用者識別碼" : "例如：隔壁王叔叔"} />
      {#if !linking}
        <p class="mt-2 text-right text-xs text-content-muted">{value.length} / 100</p>
      {/if}
    </div>
    {#if linking}
      <p class="rounded-control bg-warning-soft p-3 text-sm text-warning">
        目前無法自行解除關聯，請確認使用者識別碼正確。
      </p>
    {:else if action.type === "create"}
      <p class="text-sm text-content-muted">借閱者無須註冊即可建立借閱紀錄。</p>
    {/if}
    {#if error}<FormMessage message={error} />{/if}
    <footer class="flex justify-end gap-3">
      <button type="button" class="button button-secondary" disabled={submitting} onclick={onClose}>取消</button>
      <div><SubmitButton label={labels[action.type]} {disabled} isSubmitting={submitting} /></div>
    </footer>
  </form>
</dialog>
