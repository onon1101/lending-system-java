<script lang="ts">
  import { page } from "$app/state";
  import { navigationGroups } from "../navigation/navigation-items";
  import { isNavigationActive } from "../navigation/is-navigation-active";
  import AppIcon from "$lib/features/dashboard/components/AppIcon.svelte";

  type Props = { onNavigate?: () => void };

  let { onNavigate }: Props = $props();
</script>

<nav aria-label="主要導覽" class="flex flex-col gap-8">
  {#each navigationGroups as group (group.label)}
    <div>
      <p class="mb-3 px-4 text-xs text-content-muted">
        {group.label}
      </p>

      <ul class="m-0 flex list-none flex-col gap-1 p-0">
        {#each group.items as item (item.href)}
          {@const active = isNavigationActive(page.url.pathname, item.href)}

          <li>
            <a
              href={item.href}
              onclick={onNavigate}
              aria-current={active ? "page" : undefined}
              class={[
                "flex min-h-11 items-center gap-3",
                "rounded-control px-4 py-3 text-sm",
                "transition-colors hover:no-underline",
                active
                  ? "bg-brand-soft font-semibold text-link"
                  : "text-content-muted hover:bg-surface-hover hover:text-content",
              ]}
            >
              <AppIcon name={item.icon} />
              {item.label}
            </a>
          </li>
        {/each}
      </ul>
    </div>
  {/each}
</nav>
