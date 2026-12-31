<script lang="ts">
  import type { SVGAttributes } from "svelte/elements";
  import { appIcons, type AppIconName } from "./app-icons";

  type Props = Omit<SVGAttributes<SVGSVGElement>, "name"> & {
    name: AppIconName;
    size?: number;
  };

  let { name, size = 20, class: className, ...attributes }: Props = $props();
</script>

<svg
  xmlns="http://www.w3.org/2000/svg"
  width={size}
  height={size}
  viewBox="0 0 24 24"
  fill="none"
  stroke="currentColor"
  stroke-width="1.75"
  stroke-linecap="round"
  stroke-linejoin="round"
  aria-hidden="true"
  focusable="false"
  class={className}
  {...attributes}
>
  <path d={appIcons[name]} />
</svg>
