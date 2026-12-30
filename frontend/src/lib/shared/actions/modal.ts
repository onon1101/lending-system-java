let openModals = 0;
let previousOverflow = '';

/** Keep the native modal and scroll lock alive until Svelte finishes its outro. */
export function modal(dialog: HTMLDialogElement) {
  const previouslyFocused = document.activeElement;
  dialog.showModal();

  if (openModals++ === 0) {
    previousOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
  }

  return {
    destroy() {
      dialog.close();
      if (--openModals === 0) document.body.style.overflow = previousOverflow;

      // Svelte may detach the dialog before cleanup, preventing native focus restoration.
      if (previouslyFocused instanceof HTMLElement && previouslyFocused.isConnected &&
        (document.activeElement === document.body || dialog.contains(document.activeElement))) {
        previouslyFocused.focus({ preventScroll: true });
      }
    },
  };
}
