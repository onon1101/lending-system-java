<script lang="ts">
  import { page } from "$app/state";
  import { navigationItems } from "../navigation/navigation-items";

  type Props = {
    sidebarOpen: boolean;
    onOpenSidebar: () => void;
  };

  type Breadcrumb = {
    href: string;
    label: string;
  };

  let { sidebarOpen, onOpenSidebar }: Props = $props();

  const detailLabels: Record<string, string> = {
    edit: "編輯物品",
    cover: "管理封面",
    history: "借閱歷史",
    borrow: "申請借閱",
  };

  function getBreadcrumbs(pathname: string): Breadcrumb[] {
    const segments = pathname.split("/").filter(Boolean);
    const breadcrumbs: Breadcrumb[] = [];

    for (const [index, segment] of segments.entries()) {
      const href = `/${segments.slice(0, index + 1).join("/")}`;
      const navigationItem = navigationItems.find((item) => item.href === href);

      if (navigationItem) {
        breadcrumbs.push({ href, label: navigationItem.label });
        continue;
      }

      const isItemRoute =
        segments[0] === "items" || segments[0] === "public-items";

      if (isItemRoute && index === 1) {
        breadcrumbs.push({ href, label: "物品詳情" });
        continue;
      }

      if (isItemRoute && index === 2 && detailLabels[segment]) {
        breadcrumbs.push({ href, label: detailLabels[segment] });
      }
    }

    return breadcrumbs;
  }

  let breadcrumbs = $derived(getBreadcrumbs(page.url.pathname));
</script>

<header class="border-b border-border bg-surface">
  <div class="flex min-h-20 items-center gap-4 px-4 sm:px-6 lg:px-8">
    <button
      type="button"
      onclick={onOpenSidebar}
      aria-controls="app-sidebar"
      aria-expanded={sidebarOpen}
      aria-label="開啟側邊欄"
      class="grid size-11 shrink-0 place-items-center
        rounded-control text-content-muted
        hover:bg-surface-hover hover:text-content lg:hidden"
    >
      <svg
        width="22"
        height="22"
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        stroke-width="2"
        stroke-linecap="round"
        aria-hidden="true"
      >
        <path d="M4 6h16M4 12h16M4 18h16" />
      </svg>
    </button>

    <nav aria-label="麵包屑">
      <ol
        class="flex w-full flex-wrap justify-center items-center gap-2 text-sm"
      >
        {#each breadcrumbs as breadcrumb, index}
          {#if index > 0}
            <li aria-hidden="true" class="text-content-muted">&gt;</li>
          {/if}

          <li>
            {#if index === breadcrumbs.length - 1}
              <span aria-current="page">{breadcrumb.label}</span>
            {:else}
              <a href={breadcrumb.href}>{breadcrumb.label}</a>
            {/if}
          </li>
        {/each}
      </ol>
    </nav>
  </div>
</header>
