<script lang="ts">
  import AppIcon from "../../../features/dashboard/components/AppIcon.svelte";

  type BreadcrumbPath = {
    label: string;
    href: string;
  };

  type Props = {
    paths: BreadcrumbPath[];
  };

  let { paths }: Props = $props();
</script>

<nav aria-label="麵包屑">
  <ol class="flex flex-wrap items-center gap-2">
    {#each paths as path, index}
      <li class="flex items-center gap-2">
        {#if index > 0}
          <span
            aria-hidden="true"
            class="shrink-0 text-content-muted rtl:rotate-180"
          >
            <AppIcon name="chevron-right" size={14} />
          </span>
        {/if}

        {#if index === paths.length - 1}
          <span
            aria-current="page"
            class="flex items-center gap-1.5 text-sm font-medium text-content-muted"
          >
            {#if index === 0}
              <AppIcon name="home" size={16} />
            {/if}

            {path.label}
          </span>
        {:else}
          <a
            href={path.href}
            class="flex items-center gap-1.5 text-sm font-medium
              text-content-muted hover:text-content hover:underline"
          >
            {#if index === 0}
              <AppIcon name="home" size={16} />
            {/if}

            {path.label}
          </a>
        {/if}
      </li>
    {/each}
  </ol>
</nav>
