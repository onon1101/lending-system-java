<script lang="ts">
  import { FormLabel } from "$lib/shared/components";
  import { PURCHASE_CURRENCIES, type ItemDetailsFormValue } from "../utils/item-details-form";

  let {
    value = $bindable(),
    idPrefix,
    disabled = false,
    showBasicFields = true,
  }: {
    value: ItemDetailsFormValue;
    idPrefix: string;
    disabled?: boolean;
    showBasicFields?: boolean;
  } = $props();
</script>

<fieldset {disabled} class="min-w-0 space-y-5">
  <legend class="mb-3 font-medium">物品資訊</legend>
  <div class="grid gap-5 sm:grid-cols-2">
    <div>
      <FormLabel for={`${idPrefix}-currency`} required={value.purchasePrice.trim() !== ""}>買取幣別</FormLabel>
      <select
        id={`${idPrefix}-currency`}
        class="form-input"
        bind:value={value.purchaseCurrency}
        required={value.purchasePrice.trim() !== ""}
      >
        <option value="">未填寫</option>
        {#each PURCHASE_CURRENCIES as currency}
          <option value={currency.value}>{currency.label}</option>
        {/each}
      </select>
    </div>
    <div>
      <FormLabel for={`${idPrefix}-price`} required={value.purchaseCurrency !== ""}>單件買取價格</FormLabel>
      <input
        id={`${idPrefix}-price`}
        class="form-input"
        type="text"
        inputmode="decimal"
        bind:value={value.purchasePrice}
        maxlength={11}
        pattern={"[0-9]{1,8}([.][0-9]{1,2})?"}
        required={value.purchaseCurrency !== ""}
        aria-describedby={`${idPrefix}-price-help`}
      />
    </div>
  </div>
  <p id={`${idPrefix}-price-help`} class="text-sm text-content-muted">
    幣別與價格請一起填寫或一起清空；價格最多兩位小數，0 表示免費取得。
  </p>
  <div>
    <FormLabel for={`${idPrefix}-purchase-date`}>購買時間</FormLabel>
    <input
      id={`${idPrefix}-purchase-date`}
      class="form-input"
      type="date"
      min="0001-01-01"
      max="9999-12-31"
      bind:value={value.purchaseDate}
    />
  </div>
  {#if showBasicFields}
    <div>
      <FormLabel for={`${idPrefix}-quantity`} required>持有數量</FormLabel>
      <input
        id={`${idPrefix}-quantity`}
        class="form-input"
        type="text"
        inputmode="numeric"
        pattern="[0-9]+"
        maxlength={10}
        bind:value={value.quantity}
        required
      />
    </div>
    <label class="flex items-center gap-3" for={`${idPrefix}-adult`}>
      <input
        id={`${idPrefix}-adult`}
        type="checkbox"
        bind:checked={value.isAdult}
        class="h-4 w-4"
      />
      成人物品
    </label>
  {/if}
  <div>
    <FormLabel for={`${idPrefix}-material`}>材質</FormLabel>
    <input id={`${idPrefix}-material`} class="form-input" bind:value={value.material} maxlength={255} />
  </div>
  <div>
    <FormLabel for={`${idPrefix}-author`}>作者</FormLabel>
    <input id={`${idPrefix}-author`} class="form-input" bind:value={value.author} maxlength={255} />
  </div>
  <div>
    <FormLabel for={`${idPrefix}-circle`}>社團</FormLabel>
    <input id={`${idPrefix}-circle`} class="form-input" bind:value={value.circle} maxlength={255} />
  </div>
</fieldset>
