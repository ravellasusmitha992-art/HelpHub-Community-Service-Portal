import React, { useMemo, useState } from 'react';
import { reportsForRole } from './catalog.js';
import { comparePeriods, exportReport, runReport, scopeRows, sortRows } from './engine.js';
import { status } from './values.js';
import './insights.css';

const groups = {
  requests: 'Help requests',
  donations: 'Donations',
  tasks: 'Volunteer tasks',
  campaigns: 'Campaigns',
  recurring: 'Recurring donations',
  pickups: 'Pickups',
  notifications: 'Notifications',
  volunteers: 'Volunteers'
};

function today() {
  return new Date().toISOString().slice(0, 10);
}

const initialFilters = () => ({
  start: '',
  end: '',
  asOf: today(),
  status: 'ALL',
  query: ''
});

function display(value) {
  if (value == null) return '—';
  if (typeof value === 'number') return value.toLocaleString(undefined, {maximumFractionDigits: 2});
  return value;
}

function downloadCsv(result, rows) {
  const blob = new Blob(['\uFEFF', exportReport(result, rows)], {
    type: 'text/csv;charset=utf-8'
  });
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = 'helphub-' + result.reportId + '.csv';
  document.body.appendChild(anchor);
  anchor.click();
  anchor.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

function ReportPicker({ available, selected, onSelect, search, onSearch }) {
  const bySource = Object.entries(groups).map(([source, label]) => ({
    label,
    reports: available.filter(report => report.source === source &&
      [report.title, report.description].some(value => value.toLowerCase().includes(search.toLowerCase())))
  })).filter(item => item.reports.length);
  return (
    <aside className="insights-picker">
      <h2>Report library</h2>
      <label className="insights-field">
        Find a report
        <input value={search} onChange={event => onSearch(event.target.value)}
          placeholder="Search reports" type="search"/>
      </label>
      <div className="insights-report-list">
        {bySource.map(group => (
          <section key={group.label}>
            <h3>{group.label}</h3>
            {group.reports.map(report => (
              <button key={report.id} type="button"
                aria-pressed={selected === report.id}
                onClick={() => onSelect(report.id)}>
                {report.title}
              </button>
            ))}
          </section>
        ))}
        {!bySource.length && <p>No matching reports.</p>}
      </div>
    </aside>
  );
}

function FilterPanel({ report, filters, options, change, onReset }) {
  return (
    <div className="insights-filters">
      {report.dateField && <>
        <label className="insights-field">
          From ({report.dateField.replace(/([A-Z])/g, ' $1').toLowerCase()})
          <input type="date" value={filters.start}
            onChange={event => change('start', event.target.value)}/>
        </label>
        <label className="insights-field">
          Through
          <input type="date" value={filters.end}
            onChange={event => change('end', event.target.value)}/>
        </label>
      </>}
      <label className="insights-field">
        Reference date (UTC)
        <input type="date" value={filters.asOf}
          onChange={event => change('asOf', event.target.value)}/>
      </label>
      {options.length > 0 && report.source !== 'volunteers' && report.source !== 'notifications' && (
        <label className="insights-field">
          Current status
          <select value={filters.status} onChange={event => change('status', event.target.value)}>
            <option value="ALL">All statuses</option>
            {options.map(value => <option key={value} value={value}>{value}</option>)}
          </select>
        </label>
      )}
      <label className="insights-field">
        Find a group
        <input type="search" value={filters.query} onChange={event => change('query', event.target.value)}/>
      </label>
      <button type="button" className="secondary" onClick={onReset}>Reset filters</button>
    </div>
  );
}

function MetricCards({ result }) {
  return (
    <div className="insights-metrics">
      {result.columns.slice(1).map(column => (
        <article key={column.key} className="insights-metric">
          <span>{column.title}</span>
          <strong>{display(result.totals[column.key])}</strong>
        </article>
      ))}
    </div>
  );
}

function ReportChart({ result }) {
  const [metric, setMetric] = useState('records');
  const metrics = result.columns.slice(1);
  const column = metrics.find(item => item.key === metric) || metrics[0];
  const sorted = sortRows(result.rows, column.key, 'desc').slice(0, 12);
  const maximum = Math.max(1, ...sorted.map(row => typeof row[column.key] === 'number' ? row[column.key] : 0));
  return (
    <section className="insights-card">
      <div className="insights-row">
        <h3>Group comparison</h3>
        <label className="insights-field">
          Metric
          <select value={column.key} onChange={event => setMetric(event.target.value)}>
            {metrics.map(item => <option key={item.key} value={item.key}>{item.title}</option>)}
          </select>
        </label>
      </div>
      <div className="insights-chart" role="img" aria-label={column.title + ' by group'}>
        {sorted.map(row => {
          const value = row[column.key];
          return (
            <div key={row.group} className="insights-bar-row">
              <span>{row.group}</span>
              <div className="insights-bar-track" aria-hidden="true">
                <div className="insights-bar" style={{width: (Math.max(0, value || 0) / maximum * 100) + '%'}}/>
              </div>
              <strong>{display(value)}</strong>
            </div>
          );
        })}
      </div>
      {result.rows.length > 12 && <p className="insights-muted">Showing the 12 highest groups. All groups remain available in the table.</p>}
    </section>
  );
}

function ReportTable({ result, rows, sort, onSort }) {
  return (
    <section className="insights-card">
      <div className="insights-row">
        <h3>Detailed breakdown</h3>
        <button type="button" className="secondary" onClick={() => downloadCsv(result, rows)}>Download CSV</button>
      </div>
      <div className="insights-table-scroll">
        <table className="insights-table">
          <thead>
            <tr>
              {result.columns.map(column => (
                <th scope="col" key={column.key}
                  aria-sort={sort.column === column.key ? (sort.direction === 'asc' ? 'ascending' : 'descending') : 'none'}>
                  <button type="button" onClick={() => onSort(column.key)}>
                    {column.title}{sort.column === column.key ? (sort.direction === 'asc' ? ' ↑' : ' ↓') : ''}
                  </button>
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {rows.map(row => (
              <tr key={row.group}>
                {result.columns.map((column, index) => index === 0 ?
                  <th key={column.key} scope="row">{row[column.key]}</th> :
                  <td key={column.key}>{display(row[column.key])}</td>)}
              </tr>
            ))}
          </tbody>
          <tfoot>
            <tr>
              {result.columns.map((column, index) => index === 0 ?
                <th key={column.key} scope="row">{result.totals[column.key]}</th> :
                <td key={column.key}>{display(result.totals[column.key])}</td>)}
            </tr>
          </tfoot>
        </table>
      </div>
      <p className="insights-muted">A dash indicates unavailable data; rates and averages are recalculated across all matching records.</p>
    </section>
  );
}

function ComparisonPanel({ report, snapshot, actor, filters, current }) {
  const [enabled, setEnabled] = useState(false);
  const [start, setStart] = useState('');
  const [end, setEnd] = useState('');
  const [asOf, setAsOf] = useState(today());
  const comparison = useMemo(() => {
    if (!enabled || !start || !end || !current) return null;
    try {
      const baseline = runReport(report, snapshot, actor, {...filters, start, end, asOf});
      return {rows: comparePeriods(current, baseline)};
    } catch (error) {
      return {error: error.message};
    }
  }, [enabled, start, end, asOf, current, report, snapshot, actor, filters]);
  if (!report.dateField) return null;
  return (
    <section className="insights-card">
      <div className="insights-row">
        <h3>Compare date ranges</h3>
        <label className="insights-toggle">
          <input type="checkbox" checked={enabled} onChange={event => setEnabled(event.target.checked)}/>
          Enable comparison
        </label>
      </div>
      {enabled && <>
        <p className="insights-muted">Comparison uses current records grouped by their date fields. It is not a historical snapshot of past statuses.</p>
        <div className="insights-filters">
          <label className="insights-field">Baseline from
            <input type="date" value={start} onChange={event => setStart(event.target.value)}/>
          </label>
          <label className="insights-field">Baseline through
            <input type="date" value={end} onChange={event => setEnd(event.target.value)}/>
          </label>
          <label className="insights-field">Baseline reference date
            <input type="date" value={asOf} onChange={event => setAsOf(event.target.value)}/>
          </label>
        </div>
        {comparison?.error && <p role="alert" className="error">{comparison.error}</p>}
        {comparison?.rows && (
          <div className="insights-table-scroll">
            <table className="insights-table">
              <thead><tr><th>Group</th><th>Metric</th><th>Selected</th><th>Baseline</th><th>Difference</th></tr></thead>
              <tbody>
                {comparison.rows.map(row => (
                  <tr key={JSON.stringify([row.group, row.metric])}>
                    <th scope="row">{row.group}</th>
                    <td>{row.metric}</td>
                    <td>{display(row.current)}</td>
                    <td>{display(row.baseline)}</td>
                    <td>{display(row.difference)}</td>
                  </tr>
                ))}
                {!comparison.rows.length && <tr><td colSpan="5">No matching groups in either period.</td></tr>}
              </tbody>
            </table>
          </div>
        )}
      </>}
    </section>
  );
}

export default function InsightsPage({ user, snapshot, loading, loadError }) {
  const available = useMemo(() => reportsForRole(user.role), [user.role]);
  const [selected, setSelected] = useState(available[0]?.id);
  const [search, setSearch] = useState('');
  const [filters, setFilters] = useState(initialFilters);
  const [sort, setSort] = useState({column: 'records', direction: 'desc'});
  const report = available.find(item => item.id === selected) || available[0];
  const statusOptions = useMemo(() => report ? [...new Set(scopeRows(report.source, snapshot, user)
    .filter(row => row.status != null).map(row => status(row.status)))].sort() : [], [report, snapshot, user]);
  const calculation = useMemo(() => {
    if (!report) return {};
    try {
      return {result: runReport(report, snapshot, user, filters)};
    } catch (error) {
      return {error: error.message};
    }
  }, [report, snapshot, user, filters]);
  const {result, error} = calculation;
  const sorted = useMemo(() => result ? sortRows(result.rows, sort.column, sort.direction) : [], [result, sort]);
  const choose = id => {
    setSelected(id);
    setFilters(initialFilters());
    setSort({column:'records', direction:'desc'});
  };
  const toggleSort = column => setSort(previous => ({
    column,
    direction: previous.column === column && previous.direction === 'desc' ? 'asc' : 'desc'
  }));
  if (!report) return <div className="panel">No reports available for this role.</div>;
  return (
    <div className="insights-page">
      <ReportPicker available={available} selected={report.id} onSelect={choose} search={search} onSearch={setSearch}/>
      <div className="insights-content">
        <section className="insights-card insights-heading">
          <h2>{report.title}</h2>
          <p>{report.description}</p>
          <FilterPanel report={report} filters={filters} options={statusOptions}
            change={(key,value) => setFilters(previous => ({...previous,[key]:value}))}
            onReset={() => setFilters(initialFilters())}/>
          {loading && <p role="status">Refreshing report inputs…</p>}
          {loadError && <p className="insights-muted">Some source data could be incomplete. Refresh before exporting.</p>}
          {error && <p className="error" role="alert">{error}</p>}
        </section>
        {result && <>
          <p className="insights-muted" role="status">{result.filteredCount} matching records of {result.visibleCount} visible records.</p>
          <MetricCards result={result}/>
          {result.rows.length ? <>
            <ReportChart key={report.id} result={result}/>
            <ReportTable result={result} rows={sorted} sort={sort} onSort={toggleSort}/>
          </> : <section className="insights-card"><h3>No matching records</h3><p>Try removing filters or refresh the workspace data.</p></section>}
          <ComparisonPanel key={report.id} report={report} snapshot={snapshot} actor={user} filters={filters} current={result}/>
        </>}
      </div>
    </div>
  );
}
