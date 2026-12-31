<script lang="ts">
  import PageContainer from "../../../lib/shared/components/layout/PageContainer.svelte";
  import Breadcrumb from "../../../lib/shared/components/navigation/Breadcrumb.svelte";
</script>

<svelte:head>
  <title>ItemCard 元件預覽</title>
  <meta name="robots" content="noindex" />
</svelte:head>

<PageContainer>
  <Breadcrumb
    paths={[
      { label: "首頁", href: "/dashboard" },
      { label: "物品列表", href: "/items" },
      { label: "物品詳情", href: "/items/123" },
    ]}
  />
</PageContainer>
