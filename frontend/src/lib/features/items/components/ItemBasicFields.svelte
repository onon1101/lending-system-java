<script lang="ts">
  import { FormLabel } from "$lib/shared/components";

  let {
    name = $bindable(""),
    description = $bindable(""),
    quantity = $bindable("1"),
    isAdult = $bindable(false),
    disabled = false,
  }: {
    name: string;
    description: string;
    quantity: string;
    isAdult: boolean;
    disabled?: boolean;
  } = $props();

  const MIN_QUANTITY = 1;
  const MAX_QUANTITY = 2147483647;
  const numericQuantity = $derived(Number(quantity));
  const validQuantity = $derived(
    /^\d+$/.test(quantity) &&
      Number.isInteger(numericQuantity) &&
      numericQuantity >= MIN_QUANTITY &&
      numericQuantity <= MAX_QUANTITY,
  );

  function changeQuantity(delta: number) {
    if (!validQuantity) return;
    quantity = String(Math.min(MAX_QUANTITY, Math.max(MIN_QUANTITY, numericQuantity + delta)));
  }
</script>

<fieldset {disabled} class="min-w-0 space-y-6">
  <legend class="sr-only">基本資料</legend>
  <div class="grid gap-5 sm:grid-cols-[minmax(0,1fr)_10rem]">
    <div>
      <FormLabel for="create-item-name" required>物品名稱</FormLabel>
      <input
        id="create-item-name"
        class="form-input"
        bind:value={name}
        maxlength={100}
        required
        placeholder="例如：富士 X100VI 相機"
      />
    </div>
    <div>
      <FormLabel for="create-item-quantity" required>持有數量</FormLabel>
      <div class="flex items-center rounded-control border border-border bg-field focus-within:ring-2 focus-within:ring-brand">
        <button
          type="button"
          class="p-3 text-link disabled:opacity-40"
          aria-label="減少數量"
          disabled={!validQuantity || numericQuantity <= MIN_QUANTITY}
          onclick={() => changeQuantity(-1)}
        >−</button>
        <input
          id="create-item-quantity"
          class="min-w-0 w-full bg-transparent py-3 text-center"
          type="text"
          inputmode="numeric"
          pattern="[0-9]+"
          maxlength={10}
          bind:value={quantity}
          required
        />
        <button
          type="button"
          class="p-3 text-link disabled:opacity-40"
          aria-label="增加數量"
          disabled={!validQuantity || numericQuantity >= MAX_QUANTITY}
          onclick={() => changeQuantity(1)}
        >＋</button>
      </div>
    </div>
  </div>
  <div>
    <FormLabel for="create-item-description">物品描述（選填）</FormLabel>
    <textarea
      id="create-item-description"
      class="form-input min-h-36 resize-y"
      bind:value={description}
      maxlength={2000}
      placeholder="可補充物品狀況、隨附配件或使用注意事項"
    ></textarea>
  </div>
  <label class="relative inline-flex cursor-pointer items-center gap-3">
    <input type="checkbox" role="switch" bind:checked={isAdult} class="peer absolute left-0 top-0 z-10 h-6 w-11 cursor-pointer opacity-0" />
    <span
      aria-hidden="true"
      class="relative h-6 w-11 rounded-full bg-border transition-colors
        peer-checked:bg-brand peer-focus-visible:ring-2 peer-focus-visible:ring-link
        peer-focus-visible:ring-offset-2 after:absolute after:left-1 after:top-1
        after:size-4 after:rounded-full after:bg-white after:transition-transform
        peer-checked:after:translate-x-5"
    ></span>
    成人物品
  </label>
</fieldset>
