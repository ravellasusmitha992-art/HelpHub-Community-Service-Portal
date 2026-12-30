import { dateKey, distinctRows, email, label, owns, status, text } from './values.js';
import { csvField } from '../donationHistory.js';

const sources = {
  requests: ['USER', 'ADMIN', 'NGO'],
  donations: ['DONOR', 'ADMIN', 'NGO'],
  tasks: ['VOLUNTEER', 'ADMIN', 'NGO'],
  campaigns: ['DONOR', 'NGO'],
  recurring: ['DONOR'],
  pickups: ['DONOR', 'NGO'],
  notifications: ['NGO'],
  volunteers: ['NGO']
};

export function scopeRows(source, snapshot, actor) {
  if (!sources[source]?.includes(actor?.role)) return [];
  const ngoPickupIds = source === 'pickups' && actor.role === 'NGO'
    ? new Set(scopeRows('donations', snapshot, actor).filter(row => owns(row, 'ngoEmail', actor)).map(row => String(row.id)))
    : null;
  return distinctRows(snapshot?.[source]).filter(row => {
    switch (source) {
      case 'requests':
        if (actor.role === 'USER') return owns(row, 'requesterEmail', actor);
        if (actor.role === 'NGO') return owns(row, 'managedByNgoEmail', actor) ||
          (!email(row.managedByNgoEmail) && ['PENDING', 'APPROVED'].includes(status(row.status)));
        return true;
      case 'donations':
        if (actor.role === 'DONOR') return owns(row, 'donorEmail', actor);
        if (actor.role === 'NGO') return owns(row, 'ngoEmail', actor) || !email(row.ngoEmail);
        return true;
      case 'tasks':
        if (actor.role === 'VOLUNTEER') return owns(row, 'volunteerEmail', actor) ||
          (!email(row.volunteerEmail) && status(row.status) === 'AVAILABLE');
        if (actor.role === 'NGO') return owns(row, 'assignedNgoEmail', actor) ||
          (!email(row.assignedNgoEmail) && !email(row.volunteerEmail) && status(row.status) === 'AVAILABLE');
        return true;
      case 'campaigns':
        return actor.role !== 'NGO' || owns(row, 'createdByNgoEmail', actor);
      case 'recurring':
        return owns(row, 'donorEmail', actor);
      case 'pickups':
        if (actor.role === 'DONOR') return owns(row, 'donorEmail', actor);
        return ngoPickupIds.has(String(row.donationId));
      case 'notifications':
        return owns(row, 'recipientEmail', actor);
      default:
        return true;
    }
  });
}

export const count = (key, title, predicate = () => true) => ({key, title, kind: 'count', predicate});
export const sum = (key, title, value, divisor = 1) => ({key, title, kind: 'sum', value, divisor});
export const average = (key, title, value, divisor = 1) => ({key, title, kind: 'average', value, divisor});
export const percent = (key, title, predicate, denominator = () => true) => ({key, title, kind: 'percent', predicate, denominator});
export const unique = (key, title, value) => ({key, title, kind: 'unique', value});
export const median = (key, title, value) => ({key, title, kind: 'median', value});

export function validateReport(report) {
  if (!report.id || !report.roles?.length || !sources[report.source]?.length ||
      typeof report.group !== 'function' || !report.metrics?.length) throw new Error('Invalid report definition');
  if (report.roles.some(role => !sources[report.source].includes(role))) throw new Error('Invalid source role');
  if (new Set(report.metrics.map(metric => metric.key)).size !== report.metrics.length) throw new Error('Duplicate metric key');
  return report;
}

export function normalizedFilters(filters = {}) {
  const start = text(filters.start);
  const end = text(filters.end);
  if (start && dateKey(start) !== start) throw new Error('Choose a valid start date.');
  if (end && dateKey(end) !== end) throw new Error('Choose a valid end date.');
  if (start && end && start > end) throw new Error('Start date must be on or before end date.');
  const asOf = text(filters.asOf) || new Date().toISOString().slice(0, 10);
  if (dateKey(asOf) !== asOf) throw new Error('Choose a valid reference date.');
  return {
    start,
    end,
    asOf,
    status: text(filters.status) || 'ALL',
    query: text(filters.query).toLocaleLowerCase().slice(0, 100)
  };
}

export function matchesFilters(row, report, filters, actor) {
  if (report.include && !report.include(row, filters, actor)) return false;
  if (filters.status !== 'ALL' && status(row.status) !== filters.status) return false;
  if (filters.start || filters.end) {
    const date = dateKey(row[report.dateField]);
    if (!date || (filters.start && date < filters.start) || (filters.end && date > filters.end)) return false;
  }
  return true;
}

function round(value) {
  return Math.round((value + Number.EPSILON) * 100) / 100;
}

function validValues(rows, metric, filters, actor) {
  return rows.map(row => metric.value(row, filters, actor))
    .filter(value => typeof value === 'number' && Number.isFinite(value) && value >= 0);
}

export function calculateMetric(rows, metric, filters, actor) {
  if (metric.kind === 'count') return rows.filter(row => metric.predicate(row, filters, actor)).length;
  if (metric.kind === 'percent') {
    const denominator = rows.filter(row => metric.denominator(row, filters, actor));
    return denominator.length ? round(100 * denominator.filter(row => metric.predicate(row, filters, actor)).length / denominator.length) : null;
  }
  if (metric.kind === 'unique') return new Set(rows.map(row => metric.value(row, filters, actor)).filter(value => value !== null && value !== undefined && value !== '')).size;
  const values = validValues(rows, metric, filters, actor);
  if (metric.kind === 'median') {
    if (!values.length) return null;
    const ordered = values.slice().sort((a, b) => a - b);
    const middle = Math.floor(ordered.length / 2);
    return round(ordered.length % 2 ? ordered[middle] : (ordered[middle - 1] + ordered[middle]) / 2);
  }
  const total = values.reduce((result, value) => result + value, 0) / (metric.divisor || 1);
  return metric.kind === 'average' ? (values.length ? round(total / values.length) : null) : round(total);
}

export function runReport(report, snapshot, actor, options = {}) {
  validateReport(report);
  if (!report.roles.includes(actor?.role)) throw new Error('Report is not available for this role.');
  const filters = normalizedFilters(options);
  const visible = scopeRows(report.source, snapshot, actor);
  const selected = visible.filter(row => matchesFilters(row, report, filters, actor));
  const groups = new Map();
  for (const row of selected) {
    const key = label(report.group(row, filters, actor));
    if (filters.query && !key.toLocaleLowerCase().includes(filters.query)) continue;
    const current = groups.get(key) || [];
    current.push(row);
    groups.set(key, current);
  }
  const matching = [...groups.values()].flat();
  const columns = [{ key: 'group', title: report.groupTitle }, ...report.metrics.map(({key, title}) => ({key, title}))];
  const rows = [...groups.entries()].map(([group, items]) => {
    const result = { group };
    for (const metric of report.metrics) result[metric.key] = calculateMetric(items, metric, filters, actor);
    return result;
  }).sort((a, b) => a.group.localeCompare(b.group, undefined, { numeric: true }));
  const totals = { group: 'All matching records' };
  for (const metric of report.metrics) totals[metric.key] = calculateMetric(matching, metric, filters, actor);
  return { reportId: report.id, columns, rows, totals, filteredCount: matching.length, visibleCount: visible.length, filters };
}

export function sortRows(rows, column, direction = 'asc') {
  const multiplier = direction === 'desc' ? -1 : 1;
  return [...rows].sort((a, b) => {
    const x = a[column], y = b[column];
    if (x == null) return y == null ? 0 : 1;
    if (y == null) return -1;
    if (typeof x === 'number' && typeof y === 'number') return (x - y) * multiplier;
    return String(x).localeCompare(String(y), undefined, { numeric: true }) * multiplier;
  });
}

export function exportReport(result, rows = result.rows) {
  return [
    result.columns.map(column => column.title),
    ...rows.map(row => result.columns.map(column => row[column.key])),
    result.columns.map(column => result.totals[column.key])
  ].map(row => row.map(csvField).join(',')).join('\r\n') + '\r\n';
}

export function comparePeriods(current, previous) {
  if (current.reportId !== previous.reportId) throw new Error('Select the same report for both periods.');
  const metrics = current.columns.slice(1);
  const labels = new Set([...current.rows.map(row => row.group), ...previous.rows.map(row => row.group)]);
  const lookup = rows => new Map(rows.map(row => [row.group, row]));
  const now = lookup(current.rows);
  const before = lookup(previous.rows);
  return [...labels].sort().flatMap(group => metrics.map(metric => {
    const value = now.get(group)?.[metric.key] ?? null;
    const baseline = before.get(group)?.[metric.key] ?? null;
    return {
      group,
      metric: metric.title,
      current: value,
      baseline,
      difference: typeof value === 'number' && typeof baseline === 'number' ? round(value - baseline) : null
    };
  }));
}
