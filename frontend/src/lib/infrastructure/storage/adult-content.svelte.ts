import { browser } from "$app/environment";

export const ADULT_CONTENT_KEY = "adultContentAcknowledged";
export const adultContent = $state({ acknowledged: false });

function removeLocalCopy(): void {
  try { localStorage.removeItem(ADULT_CONTENT_KEY); } catch { /* Storage unavailable. */ }
}

export function acknowledgeAdultContent(): void {
  if (!browser) return;
  adultContent.acknowledged = true;
  // The tab-scoped copy survives reloads but expires when the tab closes.
  try { sessionStorage.setItem(ADULT_CONTENT_KEY, "true"); } catch { /* Keep in-memory state. */ }
  try { localStorage.setItem(ADULT_CONTENT_KEY, "true"); } catch { /* Keep tab-scoped state. */ }
}

export function resetAdultContent(): void {
  if (!browser) return;
  adultContent.acknowledged = false;
  try { sessionStorage.removeItem(ADULT_CONTENT_KEY); } catch { /* Storage unavailable. */ }
  removeLocalCopy();
}

export function initializeAdultContent(): () => void {
  const restore = () => {
    try {
      adultContent.acknowledged = sessionStorage.getItem(ADULT_CONTENT_KEY) === "true";
    } catch {
      adultContent.acknowledged = false;
    }
    if (adultContent.acknowledged) {
      try { localStorage.setItem(ADULT_CONTENT_KEY, "true"); } catch { /* Storage unavailable. */ }
    } else {
      removeLocalCopy();
    }
  };
  restore();
  // pagehide also fires on reload: remove only the persistent copy, retaining the tab session.
  window.addEventListener("pagehide", removeLocalCopy);
  window.addEventListener("pageshow", restore);
  return () => {
    window.removeEventListener("pagehide", removeLocalCopy);
    window.removeEventListener("pageshow", restore);
    removeLocalCopy();
  };
}
