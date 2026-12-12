<script lang="ts">
  import { roleOptions, statusOptions, type OrdersPage } from '../orders-page.svelte';

  let { page }: { page: OrdersPage } = $props();
</script>

<div role="group" aria-label="訂單類型" class="mb-5 flex gap-2 border-b border-slate-700">
  {#each roleOptions as option (option.value)}
    <button
      type="button"
      value={option.value}
      aria-pressed={page.role === option.value}
      onclick={page.onRoleChange}
      class="min-h-11 border-b-2 px-4 text-sm font-semibold focus-visible:outline-2
        focus-visible:-outline-offset-2 focus-visible:outline-blue-300
        {page.role === option.value
          ? 'border-blue-300 text-blue-200'
          : 'border-transparent text-slate-300 hover:bg-slate-800'}"
    >
      {option.label}
    </button>
  {/each}
</div>

<div class="mb-4 flex flex-wrap items-center justify-between gap-3">
  <label class="flex items-center gap-3 text-sm text-slate-300">
    訂單狀態
    <select
      value={page.status}
      onchange={page.onStatusChange}
      class="min-h-11 rounded-lg border border-slate-600 bg-slate-900 px-3 text-base
        text-slate-100 [color-scheme:dark] focus-visible:outline-2 focus-visible:outline-blue-300"
    >
      <option value="">全部狀態</option>
      {#each statusOptions as [value, label] (value)}
        <option {value}>{label}</option>
      {/each}
    </select>
  </label>

  <p role="status" class="text-sm text-slate-300">
    {#if page.result}本頁 {page.result.orders.length} 筆訂單{/if}
  </p>
</div>
