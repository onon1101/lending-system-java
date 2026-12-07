<script lang="ts">
  import { formatDate } from "$lib/shared/utils/format-date";
  import type { ItemDetail } from "../../types/item.types";
  import { getAvailabilityLabel } from "../../utils/item-availability";

  let { item }: { item: ItemDetail } = $props();

  const rows = $derived([
    { label: "擁有者", value: item.ownerUsername },
    {
      label: "是否可用",
      value: getAvailabilityLabel(item.availability, true),
    },
    { label: "建立時間", value: formatDate(item.createdAt) },
    { label: "更新時間", value: formatDate(item.updatedAt) },
  ]);
</script>

<section
  aria-labelledby="item-information-heading"
  class="border-t border-white/10 pt-6"
>
  <h2 id="item-information-heading" class="text-lg font-semibold">基本資訊</h2>

  <dl class="mt-4 space-y-4 text-sm">
    {#each rows as row (row.label)}
      <div class="grid grid-cols-[5rem_minmax(0,1fr)] gap-4">
        <dt class="text-slate-400">{row.label}</dt>
        <dd class="break-words text-slate-200">{row.value}</dd>
      </div>
    {/each}
  </dl>
</section>
