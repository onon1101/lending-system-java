type AvatarFormOptions = {
  src: () => string|null|undefined; name: () => string;
};

export function createAvatarForm(options: AvatarFormOptions) {
  let imageFailed = $state(false);

  const imageSrc = $derived(options.src()?.trim() || null);
  const displayName = $derived(options.name().trim());

  $effect(() => {
    imageSrc;
    imageFailed = false;
  });

  return {
    get imageSrc() {
      return imageSrc;
    },
    get displayName() {
      return displayName;
    },
    get imageFailed() {
      return imageFailed;
    },
    handleImageError() {
      imageFailed = true;
    },
  };
}
