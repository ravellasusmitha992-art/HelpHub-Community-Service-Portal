import {copyToClipboard} from './clipboard.js';

export function copyRequestId(id, clipboard = globalThis.navigator?.clipboard) {
  return copyToClipboard(id, clipboard);
}
