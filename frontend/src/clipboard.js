export async function copyToClipboard(id, clipboard = globalThis.navigator?.clipboard) {
  if (id === null || id === undefined || id === '') return false;
  if (!clipboard || typeof clipboard.writeText !== 'function') return false;
  try {
    await clipboard.writeText(String(id));
    return true;
  } catch {
    return false;
  }
}
