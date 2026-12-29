<script lang="ts">
  import { formatDate } from "$lib/shared/utils/format-date";
  import type { ItemDetail } from "../../types/item.types";

  let { item }: { item: ItemDetail } = $props();

  const detailRows = $derived(
    item.quantity === undefined ? [] : [
      {
        label: "買取價格",
        value: item.purchasePrice != null && item.purchaseCurrency
          ? new Intl.NumberFormat("zh-TW", {
              style: "currency",
              currency: item.purchaseCurrency,
              currencyDisplay: "code",
              minimumFractionDigits: 2,
              maximumFractionDigits: 2,
            }).format(item.purchasePrice)
          : "未填寫",
      },
      { label: "購買時間", value: item.purchaseDate || "未填寫" },
      { label: "持有數量", value: String(item.quantity) },
      { label: "成人物品", value: item.isAdult === undefined ? "未提供" : item.isAdult ? "是" : "否" },
      { label: "材質", value: item.material || "未填寫" },
      { label: "作者", value: item.author || "未填寫" },
      { label: "社團", value: item.circle || "未填寫" },
    ],
  );

  const rows = $derived([
    ...detailRows,
    { label: "擁有者", value: item.ownerUsername },
  ]);

  const advancedRows = $derived([
    { label: "建立時間", value: formatDate(item.createdAt) },
    { label: "更新時間", value: formatDate(item.updatedAt) },
  ]);
</script>

<section
  aria-labelledby="item-information-heading"
  class="border-t border-border pt-6 text-content"
>
  <h2 id="item-information-heading" class="text-lg font-semibold">基本資訊</h2>

  <dl class="mt-4 space-y-4 text-sm">
    {#each rows as row (row.label)}
      <div class="grid grid-cols-[5rem_minmax(0,1fr)] gap-4">
        <dt class="text-content-muted">{row.label}</dt>
        <dd class="wrap-anywhere">{row.value}</dd>
      </div>
    {/each}
  </dl>
</section>

<section
  aria-labelledby="item-advanced-information-heading"
  class="border-t border-border pt-6 text-content"
>
  <h2 id="item-advanced-information-heading" class="text-lg font-semibold">進階資訊</h2>

  <dl class="mt-4 space-y-4 text-sm">
    {#each advancedRows as row (row.label)}
      <div class="grid grid-cols-[5rem_minmax(0,1fr)] gap-4">
        <dt class="text-content-muted">{row.label}</dt>
        <dd class="wrap-anywhere">{row.value}</dd>
      </div>
    {/each}
  </dl>
</section>
