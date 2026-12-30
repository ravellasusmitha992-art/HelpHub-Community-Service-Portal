export const DAY = 86400000;
export const HOUR = 3600000;

export function text(value) {
  return typeof value === 'string' ? value.trim() : '';
}

export function label(value, fallback = 'Not recorded') {
  return text(value) || fallback;
}

export function status(value) {
  return label(value, 'UNKNOWN').toUpperCase();
}

export function validId(value) {
  if (typeof value === 'number') return Number.isSafeInteger(value) && value > 0 ? String(value) : null;
  const cleaned = text(value);
  return cleaned && cleaned.length <= 100 ? cleaned : null;
}

export function email(value) {
  return text(value).toLowerCase();
}

export function timestamp(value) {
  if (typeof value !== 'string') return null;
  const clean = value.trim();
  if (!/^\d{4}-\d{2}-\d{2}(?:T|$)/.test(clean)) return null;
  if (clean.includes('T') && !/(?:Z|[+-]\d{2}:\d{2})$/i.test(clean)) return null;
  const parts = clean.slice(0, 10).split('-').map(Number);
  const utcDate = new Date(Date.UTC(parts[0], parts[1] - 1, parts[2]));
  if (utcDate.getUTCFullYear() !== parts[0] || utcDate.getUTCMonth() + 1 !== parts[1] || utcDate.getUTCDate() !== parts[2]) return null;
  const parsed = Date.parse(clean);
  return Number.isFinite(parsed) ? parsed : null;
}

export function dateKey(value) {
  const parsed = timestamp(value);
  return parsed === null ? null : new Date(parsed).toISOString().slice(0, 10);
}

export function monthKey(value) {
  return dateKey(value)?.slice(0, 7) ?? 'Date unavailable';
}

export function daysBetween(start, end) {
  const a = dateKey(start);
  const b = dateKey(end);
  if (a === null || b === null) return null;
  return (Date.parse(b) - Date.parse(a)) / DAY;
}

export function elapsedHours(start, end) {
  const a = timestamp(start);
  const b = timestamp(end);
  if (a === null || b === null || b < a) return null;
  return (b - a) / HOUR;
}

export function ageBand(days) {
  if (days === null || days < 0) return 'Date unavailable';
  if (days === 0) return 'Today';
  if (days <= 3) return '1–3 days';
  if (days <= 7) return '4–7 days';
  if (days <= 14) return '8–14 days';
  if (days <= 30) return '15–30 days';
  return '31+ days';
}

export function nonnegative(value) {
  if (typeof value !== 'number' && typeof value !== 'string') return null;
  if (typeof value === 'string' && !/^\d+(?:\.\d+)?$/.test(value.trim())) return null;
  const number = Number(value);
  return Number.isFinite(number) && number >= 0 ? number : null;
}

export function moneyCents(row) {
  if (text(row.donationType).toLowerCase() !== 'money') return null;
  const raw = row.amount;
  const num = nonnegative(raw);
  if (num === null || num > 999999999.99) return null;
  const cents = Math.round(num * 100);
  if (Math.abs(num * 100 - cents) > 0.0001) return null;
  return cents;
}

export function taskHours(row) {
  if (status(row.status) !== 'COMPLETED') return null;
  return elapsedHours(row.startedAt, row.completedAt);
}

export function isRequestOpen(row) {
  return ['PENDING', 'APPROVED'].includes(status(row.status));
}

export function isDonationOpen(row) {
  return ['PENDING', 'APPROVED'].includes(status(row.status));
}

export function isTaskOpen(row) {
  return ['AVAILABLE', 'ASSIGNED', 'IN_PROGRESS'].includes(status(row.status));
}

export function isTaskAssigned(row) {
  return ['ASSIGNED', 'IN_PROGRESS'].includes(status(row.status));
}

export function isReceived(row) {
  return ['RECEIVED', 'COMPLETED'].includes(status(row.status));
}

export function owns(row, field, actor) {
  const identity = email(actor?.email);
  return Boolean(identity && email(row[field]) === identity);
}

export function campaignWindow(row, asOf) {
  const days = daysBetween(asOf, row.endDate);
  const started = daysBetween(row.startDate, asOf);
  if (days === null || started === null || days + started < 0) return 'Date unavailable';
  if (status(row.status) === 'COMPLETED') return 'Completed';
  if (days < 0) return 'Past end date';
  if (started < 0) return 'Upcoming';
  return 'Within date window';
}

export function scheduleBand(date, asOf) {
  const days = daysBetween(asOf, date);
  if (days === null) return 'Date unavailable';
  if (days < 0) return 'Overdue';
  if (days === 0) return 'Today';
  if (days <= 7) return 'Next 7 days';
  if (days <= 30) return 'Next 8–30 days';
  return 'Later';
}

export function durationBand(hours) {
  if (hours === null) return 'Time unavailable';
  if (hours < 1) return 'Under 1 hour';
  if (hours < 4) return '1–4 hours';
  if (hours < 8) return '4–8 hours';
  return '8+ hours';
}

export function distinctRows(rows) {
  if (!Array.isArray(rows)) return [];
  const seen = new Set();
  return rows.filter(row => {
    if (!row || typeof row !== 'object' || Array.isArray(row)) return false;
    const id = validId(row.id);
    if (!id) return true;
    if (seen.has(id)) return false;
    seen.add(id);
    return true;
  });
}
