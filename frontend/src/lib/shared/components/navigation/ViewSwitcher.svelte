<script lang="ts">
  import { onMount } from "svelte";
  type View = "list" | "grid";

  let {
    value,
    onchange,
    storageKey,
  }: {
    storageKey?: string;
    value: View;
    onchange: (view: View) => void;
  } = $props();

  const options = [
    { value: "list", label: "緊湊條列", icon: "☷" },
    { value: "grid", label: "方格", icon: "⊞" },
  ] as const;

  const optionWidth = 38;
  const dragThreshold = 4;

  let dragging = $state(false);
  let dragX = $state(0);

  let pointerId: number | null = null;
  let startX = 0;
  let originX = 0;
  let suppressClick = false;

  const indicatorX = $derived(
    dragging ? dragX : value === "grid" ? optionWidth : 0,
  );

  function clampPosition(position: number) {
    return Math.min(optionWidth, Math.max(0, position));
  }

  onMount(() => {
    if (!storageKey) return;

    try {
      const saved = localStorage.getItem(storageKey);
      if (saved === "list" || saved === "grid") {
        onchange(saved);
      }
    } catch {
      // Keep the current mode when browser storage is unavailable.
    }
  });

  function selectView(next: View) {
    if (next === value) return;

    onchange(next);
    if (!storageKey) return;

    try {
      localStorage.setItem(storageKey, next);
    } catch {
      // Keep switching usable when browser storage is unavailable.
    }
  }

  function handlePointerDown(event: PointerEvent) {
    if (!event.isPrimary || event.button !== 0 || pointerId !== null) {
      return;
    }

    const button = event.currentTarget as HTMLButtonElement;

    pointerId = event.pointerId;
    startX = event.clientX;
    originX = value === "grid" ? optionWidth : 0;
    dragX = originX;
    dragging = false;
    suppressClick = false;

    button.setPointerCapture(event.pointerId);
  }

  function handlePointerMove(event: PointerEvent) {
    if (event.pointerId !== pointerId) return;

    const distance = event.clientX - startX;

    if (!dragging && Math.abs(distance) < dragThreshold) {
      return;
    }

    dragging = true;
    dragX = clampPosition(originX + distance);
  }

  function handlePointerUp(event: PointerEvent) {
    if (event.pointerId !== pointerId) return;

    const wasDragging = dragging;
    const finalX = clampPosition(originX + event.clientX - startX);

    pointerId = null;
    dragging = false;
    suppressClick = wasDragging;

    if (wasDragging) {
      selectView(finalX >= optionWidth / 2 ? "grid" : "list");
    }
  }

  function handlePointerCancel(event: PointerEvent) {
    if (event.pointerId !== pointerId) return;

    pointerId = null;
    dragging = false;
    suppressClick = true;
  }

  function handleClick(event: MouseEvent, next: View) {
    // 拖曳結束產生的 click 不再次切換；鍵盤操作仍正常運作。
    if (suppressClick && event.detail !== 0) {
      suppressClick = false;
      return;
    }

    suppressClick = false;
    selectView(next);
  }
</script>

<div
  role="group"
  aria-label="檢視方式"
  class="relative inline-flex select-none rounded-xl
    border border-border bg-surface p-1
    text-sm text-content-muted"
>
  <span
    aria-hidden="true"
    class="pointer-events-none absolute top-1 left-1
      h-[38px] w-[38px] rounded-lg bg-brand-soft
      motion-reduce:transition-none"
    class:indicator-settling={!dragging}
    style:transform={`translateX(${indicatorX}px)`}
  ></span>

  {#each options as option (option.value)}
    <button
      type="button"
      aria-label={option.label}
      aria-pressed={value === option.value}
      onpointerdown={handlePointerDown}
      onpointermove={handlePointerMove}
      onpointerup={handlePointerUp}
      onpointercancel={handlePointerCancel}
      onlostpointercapture={handlePointerCancel}
      onclick={(event) => handleClick(event, option.value)}
      class="relative z-10 flex h-[38px] w-[38px]
        touch-pan-y items-center justify-center rounded-lg
        transition-colors duration-300
        focus-visible:outline-2 focus-visible:outline-offset-2
        focus-visible:outline-link aria-pressed:text-link
        motion-reduce:transition-none"
      class:cursor-grabbing={dragging}
      class:cursor-pointer={!dragging}
    >
      <span aria-hidden="true" class="pointer-events-none">
        {option.icon}
      </span>
    </button>
  {/each}
</div>

<style>
  .indicator-settling {
    transition: transform 250ms ease-in-out;
  }

  @media (prefers-reduced-motion: reduce) {
    .indicator-settling {
      transition: none;
    }
  }
</style>
