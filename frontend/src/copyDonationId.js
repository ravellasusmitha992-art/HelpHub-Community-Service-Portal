import {copyToClipboard} from './clipboard.js';

export function copyDonationId(id, clipboard = globalThis.navigator?.clipboard) {
  return copyToClipboard(id, clipboard);
}
