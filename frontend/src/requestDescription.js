export const REQUEST_DESCRIPTION_MAX_LENGTH = 255;

export function formatDescriptionCount(value, maxLength = REQUEST_DESCRIPTION_MAX_LENGTH) {
  const length = String(value ?? '').length;
  return `${length} / ${maxLength} characters`;
}
