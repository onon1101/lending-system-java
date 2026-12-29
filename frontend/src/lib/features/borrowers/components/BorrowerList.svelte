<script lang="ts">
  import AppIcon from "$lib/features/dashboard/components/AppIcon.svelte";
  import type { Borrower } from "../api/borrowers";
  import type { BorrowerDialog } from "../borrowers-page.svelte";

  let {
    borrowers,
    onOpen,
  }: {
    borrowers: Borrower[];
    onOpen: (action: BorrowerDialog) => void;
  } = $props();

  const date = new Intl.DateTimeFormat("zh-TW", {
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
  });
  const colors = ["bg-brand-soft text-link", "avatar-violet", "avatar-teal"];
  function avatarColor(id: string) {
    const sum = Array.from(id).reduce((total, c) => total + c.charCodeAt(0), 0);
    return colors[sum % colors.length];
  }
</script>

<div
  class="hidden grid-cols-[31%_20%_20%_29%] border-b border-border bg-surface-muted
  px-6 py-4 text-sm text-content-muted md:grid"
>
  <span>借閱者名稱</span><span>帳號狀態</span><span>建立日期</span>
  <span class="pr-2 text-right">操作</span>
</div>
<ul class="m-0 list-none divide-y divide-border p-0 text-sm">
  {#each borrowers as borrower (borrower.borrowerId)}
    <li
      class="grid grid-cols-[1fr_auto] items-center gap-y-1 px-4 py-3 hover:bg-surface-muted
      md:min-h-20 md:grid-cols-[31%_20%_20%_29%] md:px-6"
    >
      <div class="flex min-w-0 items-center gap-3 pr-3 font-semibold">
        <span
          aria-hidden="true"
          class="grid size-9 shrink-0 place-items-center rounded-full {avatarColor(
            borrower.borrowerId,
          )}"
        >
          {Array.from(borrower.displayName)[0]}
        </span>
        <span class="wrap-anywhere">{borrower.displayName}</span>
      </div>
      <span
        class={[
          "inline-flex items-center gap-2 justify-self-start rounded-full px-3 py-1 text-xs",
          borrower.linked
            ? "bg-success-soft text-success"
            : "bg-surface-hover text-content-muted",
        ]}
      >
        <span class="size-2 rounded-full bg-current"></span>
        {borrower.linked ? "已關聯" : "未關聯"}
      </span>
      <time
        datetime={borrower.createdAt}
        class="col-span-2 ml-12 text-content-muted md:col-span-1 md:ml-0"
      >
        <span class="md:hidden">建立於 </span>{date.format(
          new Date(borrower.createdAt),
        )}
      </time>
      <div class="col-span-2 flex flex-wrap justify-end md:col-span-1">
        {#if !borrower.linked}
          <button
            type="button"
            aria-label={`關聯 ${borrower.displayName} 的帳號`}
            class="inline-flex min-h-11 items-center gap-1.5 rounded-control px-2 text-link hover:bg-brand-soft"
            onclick={() => onOpen({ type: "link", borrower })}
          >
            <AppIcon name="link" size={16} />關聯帳號
          </button>
        {/if}
        <button
          type="button"
          aria-label={`編輯 ${borrower.displayName}`}
          class="inline-flex min-h-11 items-center gap-1.5 rounded-control px-2 hover:bg-surface-hover"
          onclick={() => onOpen({ type: "edit", borrower })}
        >
          <AppIcon name="edit" size={16} />編輯
        </button>
      </div>
    </li>
  {/each}
</ul>
