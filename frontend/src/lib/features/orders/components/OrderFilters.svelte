<script lang="ts">
  import { roleOptions, statusOptions, type OrdersPage } from '../orders-page.svelte';

  let { page }: { page: OrdersPage } = $props();
</script>

<nav aria-label="訂單類型" class="flex gap-2 border-b border-border">
  {#each roleOptions as option (option.value)}
    <button type="button" value={option.value} onclick={page.onRoleChange}
      aria-pressed={page.role === option.value}
      class="h-11 cursor-pointer px-3 font-semibold text-content-muted aria-pressed:text-link
        aria-pressed:shadow-[0_3px_var(--brand)]">
      {option.label}
    </button>
  {/each}
</nav>

<div class="mt-5 mb-3.5 flex flex-wrap items-center justify-between gap-2">
  <select aria-label="訂單狀態" value={page.status} onchange={page.onStatusChange}
    class="h-11 rounded-[9px] border border-border bg-surface px-3 text-sm text-content-muted">
    <option value="">全部狀態</option>
    {#each statusOptions as [value, label] (value)}
      <option {value}>{label}</option>
    {/each}
  </select>
  <div role="group" aria-label="檢視方式"
    class="flex rounded-xl border border-border bg-surface p-1 text-sm text-content-muted">
    {#each ['list', 'grid'] as view}
      <button type="button" aria-pressed={page.view === view}
        onclick={() => page.setView(view === 'list' ? 'list' : 'grid')}
        class="h-[38px] cursor-pointer rounded-lg px-3 hover:bg-surface-hover aria-pressed:bg-brand-soft
          aria-pressed:font-semibold aria-pressed:text-link">
        {view === 'list' ? '☷ 緊湊條列' : '⊞ 方格'}
      </button>
    {/each}
  </div>
</div>
