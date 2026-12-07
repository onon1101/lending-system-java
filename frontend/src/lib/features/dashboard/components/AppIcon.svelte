<script lang="ts">
  import { appIcons, type AppIconName } from "./app-icons";

  type Props = {
    name: AppIconName;
    size?: number;
  };

  let { name, size = 20 }: Props = $props();
</script>

<svg
  width={size}
  height={size}
  viewBox="0 0 24 24"
  fill="none"
  stroke="currentColor"
  stroke-width="1.75"
  stroke-linecap="round"
  stroke-linejoin="round"
  aria-hidden="true"
>
  <path d={appIcons[name]} />
</svg>
