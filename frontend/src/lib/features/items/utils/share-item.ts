// utils/share-item.ts
export type ShareItemResult = {
  message: string;
  manualUrl: string;
};

export async function shareItem(
  itemId: string,
): Promise<ShareItemResult> {
  const url = new URL(
    `/public-items/${encodeURIComponent(itemId)}`,
    window.location.origin,
  ).href;

  try {
    await navigator.clipboard.writeText(url);

    return {
      message: "已複製分享連結。",
      manualUrl: "",
    };
  } catch {
    return {
      message: "請手動複製下方連結。",
      manualUrl: url,
    };
  }
}
