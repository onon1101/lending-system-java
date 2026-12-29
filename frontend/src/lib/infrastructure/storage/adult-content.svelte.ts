import { browser } from "$app/environment";

export const ADULT_CONTENT_KEY = "adultContentAcknowledged";
export const adultContent = $state({ acknowledged: false });

export function acknowledgeAdultContent(): void {
  if (!browser) return;
  adultContent.acknowledged = true;
  try {
    localStorage.setItem(ADULT_CONTENT_KEY, "true");
  } catch {
    // Storage may be disabled; acknowledgement still works in the current page.
  }
}

export function resetAdultContent(): void {
  if (!browser) return;
  adultContent.acknowledged = false;
  try {
    localStorage.removeItem(ADULT_CONTENT_KEY);
  } catch {
    // Keep the in-memory state reset even when storage is unavailable.
  }
}

function syncFromStorage(): void {
  try {
    adultContent.acknowledged = localStorage.getItem(ADULT_CONTENT_KEY) === "true";
  } catch {
    adultContent.acknowledged = false;
  }
}

export function initializeAdultContent(): () => void {
  syncFromStorage();
  const onVisibilityChange = () => {
    if (document.visibilityState === "hidden") resetAdultContent();
  };
  const onStorage = (event: StorageEvent) => {
    if (event.key === ADULT_CONTENT_KEY || event.key === null) syncFromStorage();
  };
  window.addEventListener("pagehide", resetAdultContent);
  document.addEventListener("visibilitychange", onVisibilityChange);
  window.addEventListener("storage", onStorage);
  return () => {
    window.removeEventListener("pagehide", resetAdultContent);
    document.removeEventListener("visibilitychange", onVisibilityChange);
    window.removeEventListener("storage", onStorage);
    resetAdultContent();
  };
}
