<script lang="ts">
  let { href, label, class: className = "" }: {
    href: string;
    label: string;
    class?: string;
  } = $props();
</script>

<a {href} class="inline-flex items-center gap-2 text-sm text-content-muted hover:text-link {className}">
  <svg aria-hidden="true" width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
    <path d="M20 12H4m7-7-7 7 7 7" />
  </svg>
  {label}
</a>
