const text = value => String(value ?? '').trim().toLowerCase();
const matches = (values, query) => !text(query) || values.some(value => text(value).includes(text(query)));
const choice = (value, selected) => !selected || selected === 'ALL' || value === selected;

export function filterRequests(rows, options = {}) {
  const { status, category, priority, location, start, end, query } = options;
  if (start && end && start > end) return [];
  return rows.filter(row => {
    const date = String(row.createdAt ?? '').slice(0, 10);
    return choice(row.status, status) && choice(row.category, category)
      && choice(row.priority || 'MEDIUM', priority)
      && matches([row.location], location)
      && (!start || (date && date >= start))
      && (!end || (date && date <= end))
      && matches([row.category, row.description, row.location], query);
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
