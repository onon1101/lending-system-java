import { cubicOut } from 'svelte/easing';
import type { TransitionConfig } from 'svelte/transition';

type OverlayOptions = {
  variant?: 'dialog' | 'drawer' | 'toast';
};

export function overlay(
  _node: Element,
  { variant = 'dialog' }: OverlayOptions = {},
  { direction }: { direction: 'in' | 'out' | 'both' },
): TransitionConfig {
  const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  return {
    duration: reducedMotion ? 0 : direction === 'out' ? 150 : 200,
    easing: cubicOut,
    css: (progress) => `
      --overlay-progress: ${progress};
      --overlay-offset-x: ${variant === 'drawer' ? -100 * (1 - progress) : 0}%;
      --overlay-offset-y: ${variant === 'drawer' ? 0 : 12 * (1 - progress)}px;
    `,
  };
}
