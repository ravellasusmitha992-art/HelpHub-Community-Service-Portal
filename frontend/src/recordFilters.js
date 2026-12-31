const text = value => String(value ?? '').trim().toLowerCase();
const matches = (values, query) => !text(query) || values.some(value => text(value).includes(text(query)));
const choice = (value, selected) => !selected || selected === 'ALL' || value === selected;
const timestamp = value => {
  if (value === null || value === undefined || value === '') return null;
  const parsed = value instanceof Date ? value.getTime() : Date.parse(value);
  return Number.isFinite(parsed) ? parsed : null;
};

export const defaultRequestFilters = {
  query: '',
  category: 'ALL',
  priority: 'ALL',
  status: 'ALL',
  location: '',
  start: '',
  end: '',
  sort: 'newest'
};

export function filterRequests(rows, options = {}) {
  const { status, category, priority, location, start, end, query, sort = 'newest' } = options;
  if (start && end && start > end) return [];
  const order = sort === 'oldest' ? 'oldest' : 'newest';
  return rows.filter(row => {
    const date = String(row.createdAt ?? '').slice(0, 10);
    return choice(row.status, status) && choice(row.category, category)
      && choice(row.priority || 'MEDIUM', priority)
      && matches([row.location], location)
      && (!start || (date && date >= start))
      && (!end || (date && date <= end))
      && matches([row.category, row.description, row.location], query);
  }).sort((a, b) => {
    const aTime = timestamp(a.createdAt);
    const bTime = timestamp(b.createdAt);
    if (aTime === null && bTime !== null) return 1;
    if (aTime !== null && bTime === null) return -1;
    if (aTime !== null && bTime !== null && aTime !== bTime) {
      return order === 'oldest' ? aTime - bTime : bTime - aTime;
    }
    const idDiff = (Number(a.id) || 0) - (Number(b.id) || 0);
    return order === 'oldest' ? idDiff : -idDiff;
  });
}

export function filterVolunteerTasks(rows, tab, status, query) {
  if (tab === 'Activity History') return rows.filter(row => row.status === 'COMPLETED');
  return rows.filter(row => {
    const eligible = tab === 'Available Tasks'
      ? row.status === 'AVAILABLE'
      : tab === 'My Tasks' && ['ASSIGNED', 'IN_PROGRESS'].includes(row.status) && choice(row.status, status);
    return eligible && matches([row.title, row.location], query);
  });
}
