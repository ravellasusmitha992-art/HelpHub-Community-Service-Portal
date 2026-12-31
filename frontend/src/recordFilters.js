import {compareByServiceHours} from './volunteerHistory.js';

const text = value => String(value ?? '').trim().toLowerCase();
const matches = (values, query) => !text(query) || values.some(value => text(value).includes(text(query)));
const choice = (value, selected) => !selected || selected === 'ALL' || value === selected;
const timestamp = value => {
  if (value === null || value === undefined || value === '') return null;
  const parsed = value instanceof Date ? value.getTime() : Date.parse(value);
  return Number.isFinite(parsed) ? parsed : null;
};

const priorityRank = { LOW: 1, MEDIUM: 2, HIGH: 3 };
const getPriorityRank = value => {
  const key = String(value ?? '').trim().toUpperCase();
  return Object.hasOwn(priorityRank, key) ? priorityRank[key] : null;
};
const compareByDate = (a, b, order) => {
  const aTime = timestamp(a.createdAt);
  const bTime = timestamp(b.createdAt);
  if (aTime === null && bTime !== null) return 1;
  if (aTime !== null && bTime === null) return -1;
  if (aTime !== null && bTime !== null && aTime !== bTime) {
    return order === 'oldest' ? aTime - bTime : bTime - aTime;
  }
  const idDiff = (Number(a.id) || 0) - (Number(b.id) || 0);
  return order === 'oldest' ? idDiff : -idDiff;
};
const compareByPriority = (a, b, priorityOrder) => {
  const aRank = getPriorityRank(a.priority);
  const bRank = getPriorityRank(b.priority);
  if (aRank === null && bRank !== null) return 1;
  if (aRank !== null && bRank === null) return -1;
  if (aRank !== null && bRank !== null && aRank !== bRank) {
    return priorityOrder === 'lowest' ? aRank - bRank : bRank - aRank;
  }
  return 0;
};

export const defaultRequestFilters = {
  query: '',
  category: 'ALL',
  priority: 'ALL',
  status: 'ALL',
  location: '',
  start: '',
  end: '',
  sort: 'newest',
  prioritySort: 'none'
};

export function filterRequests(rows, options = {}) {
  const { status, category, priority, location, start, end, query, sort = 'newest', prioritySort = 'none' } = options;
  if (start && end && start > end) return [];
  const dateOrder = sort === 'oldest' ? 'oldest' : 'newest';
  const priorityOrder = prioritySort === 'highest' || prioritySort === 'lowest' ? prioritySort : 'none';
  return rows.filter(row => {
    const date = String(row.createdAt ?? '').slice(0, 10);
    return choice(row.status, status) && choice(row.category, category)
      && choice(row.priority || 'MEDIUM', priority)
      && matches([row.location], location)
      && (!start || (date && date >= start))
      && (!end || (date && date <= end))
      && matches([row.category, row.description, row.location], query);
  }).sort((a, b) => {
    if (priorityOrder !== 'none') {
      const priorityDiff = compareByPriority(a, b, priorityOrder);
      if (priorityDiff !== 0) return priorityDiff;
    }
    return compareByDate(a, b, dateOrder);
  });
}

export function filterVolunteerTasks(rows, tab, status, query, nameSort = 'none', hoursSort = 'none') {
  const filtered = tab === 'Activity History'
    ? rows.filter(row => row.status === 'COMPLETED')
    : rows.filter(row => {
        const eligible = tab === 'Available Tasks'
          ? row.status === 'AVAILABLE'
          : tab === 'My Tasks' && ['ASSIGNED', 'IN_PROGRESS'].includes(row.status) && choice(row.status, status);
        return eligible && matches([row.title, row.location], query);
      });
  const hoursOrder = hoursSort === 'highest' || hoursSort === 'lowest' ? hoursSort : 'none';
  const nameOrder = nameSort === 'asc' || nameSort === 'desc' ? nameSort : 'none';
  if (hoursOrder === 'none' && nameOrder === 'none') return filtered;
  return filtered.sort((a, b) => {
    if (hoursOrder !== 'none') {
      const hoursDiff = compareByServiceHours(a, b, hoursOrder);
      if (hoursDiff !== 0) return hoursDiff;
    }
    if (nameOrder !== 'none') {
      const aTitle = text(a.title);
      const bTitle = text(b.title);
      if (!aTitle && bTitle) return 1;
      if (aTitle && !bTitle) return -1;
      if (aTitle && bTitle) {
        const diff = nameOrder === 'asc' ? aTitle.localeCompare(bTitle) : bTitle.localeCompare(aTitle);
        if (diff !== 0) return diff;
      }
    }
    return (Number(a.id) || 0) - (Number(b.id) || 0);
  });
}
