<script lang="ts">
  import "../app.css";
  import { onMount } from "svelte";
  import { initializeAdultContent } from "$lib/infrastructure/storage/adult-content.svelte";

  let { children } = $props();
  onMount(initializeAdultContent);
</script>

{@render children()}
