<!--
    @example
    <script lang="ts">
        import Avatar from "$lib/shared/components/display/Avatar.svelte";
        </script>

        <Avatar src="/images/avatar.jpg" name="Chen Hsiang" size="lg" />

        <Avatar name="陳翔" size="md" />

        <div class="flex items-center gap-2">
            <Avatar name="Chen Hsiang" size="sm" decorative />
            <span>Chen Hsiang</span>
            </div>
            -->

<script lang="ts">
  import AppIcon from "$lib/features/dashboard/components/AppIcon.svelte";
  import { createAvatarForm } from "./avator-form.svelte";

  type Props = {
    src?: string | null;
    name?: string;
    size?: "sm" | "md" | "lg";
    decorative?: boolean;
    class?: string;
  };

  let {
    src = null,
    name = "",
    size = "md",
    decorative = false,
    class: className = "",
  }: Props = $props();

  const sizeClasses = {
    sm: "size-8 text-xs",
    md: "size-10 text-sm",
    lg: "size-14 text-lg",
  };

  const avatar = createAvatarForm({
    src: () => src,
    name: () => name,
  });
</script>

<span
  role={decorative ? undefined : "img"}
  aria-label={decorative ? undefined : avatar.displayName || "使用者頭像"}
  aria-hidden={decorative ? "true" : undefined}
  class={[
    "inline-flex shrink-0 select-none items-center justify-center",
    "overflow-hidden rounded-full bg-brand-soft font-semibold text-link",
    sizeClasses[size],
    className,
  ]}
>
  {#if avatar.imageSrc && !avatar.imageFailed}
    {#key avatar.imageSrc}
      <img
        src={avatar.imageSrc}
        alt=""
        class="h-full w-full object-cover"
        decoding="async"
        onerror={avatar.handleImageError}
      />
    {/key}
  {:else}
    <span aria-hidden="true">
      <AppIcon name="user" />
    </span>
  {/if}
</span>
