import test from 'node:test';
import assert from 'node:assert/strict';
import report from '../../src/insights/reports/recurringType.js';
import { runReport, exportReport, sortRows } from '../../src/insights/engine.js';

import { fixtures } from './report-fixtures.js';

const { actor, rows } = fixtures.recurring;
const expected = {
  "Food": 1,
  "Money": 2,
  "Clothes": 1
};
const reference = { asOf: '2026-06-15' };
const snapshot = { recurring: rows };

test('recurringType: exact fixture group counts', () => {
  const result = runReport(report, snapshot, actor, reference);
  const actual = Object.fromEntries(
    result.rows.map(row => [row.group, row.records])
  );
  assert.deepEqual(actual, expected);
  assert.equal(
    result.totals.records,
    4
  );
  assert.equal(result.filteredCount, 4);
  assert.equal(result.visibleCount, 4);
});

test('recurringType: empty snapshot produces no invented records', () => {
  const result = runReport(report, { recurring: [] }, actor, reference);
  assert.deepEqual(result.rows, []);
  assert.equal(result.totals.records, 0);
  assert.equal(result.filteredCount, 0);
  assert.equal(result.visibleCount, 0);
});

test('recurringType: duplicate IDs and non-record inputs are ignored', () => {
  const altered = {
    recurring: [
      ...rows,
      { ...rows[0] },
      null,
      false,
      'not a record',
      []
    ]
  };
  const original = runReport(report, snapshot, actor, reference);
  const result = runReport(report, altered, actor, reference);
  assert.deepEqual(result.rows, original.rows);
  assert.deepEqual(result.totals, original.totals);
});

test('recurringType: exact group query narrows the result', () => {
  const result = runReport(report, snapshot, actor, {
    ...reference,
    query: "food"
  });
  assert.ok(result.rows.some(row => row.group === "Food"));
  assert.ok(result.rows.every(row =>
    row.group.toLowerCase().includes("food")
  ));
  assert.equal(result.filteredCount, result.rows.reduce((sum, row) => sum + row.records, 0));
});

test('recurringType: no matching group clears totals', () => {
  const result = runReport(report, snapshot, actor, {
    ...reference,
    query: 'nonexistent-group-zz'
  });
  assert.deepEqual(result.rows, []);
  assert.equal(result.totals.records, 0);
  assert.equal(result.visibleCount, 4);
});

test('recurringType: report output contains only aggregate columns', () => {
  const result = runReport(report, snapshot, actor, reference);
  const keys = result.columns.map(column => column.key);
  assert.deepEqual(keys, [
    'group',
    "records",
    "active",
    "paused",
    "due",
    "nextWeek",
  ]);
  for (const row of result.rows) {
    assert.deepEqual(Object.keys(row), keys);
    assert.ok(!JSON.stringify(row).includes('@example.invalid'));
  }
});

test('recurringType: sorted view never mutates calculated data', () => {
  const result = runReport(report, snapshot, actor, reference);
  const original = structuredClone(result.rows);
  const ordered = sortRows(result.rows, 'records', 'desc');
  for (let index = 1; index < ordered.length; index++) {
    assert.ok(ordered[index - 1].records >= ordered[index].records);
  }
  assert.deepEqual(result.rows, original);
});

test('recurringType: CSV includes headers and matching totals', () => {
  const result = runReport(report, snapshot, actor, reference);
  const csv = exportReport(result);
  assert.ok(csv.startsWith("\"Donation type\",\"Schedules\""));
  assert.ok(csv.includes('"All matching records"'));
  assert.ok(!csv.includes('@example.invalid'));
  assert.equal(csv.split('\r\n').length, result.rows.length + 3);
});

test('recurringType: inclusive date boundaries select the expected records', () => {
  const result = runReport(report, snapshot, actor, {
    ...reference,
    start: "2026-06-01",
    end: "2026-06-01"
  });
  assert.equal(result.filteredCount, 1);
  assert.equal(result.totals.records, 1);
});

test('recurringType: reversed date window is rejected', () => {
  assert.throws(
    () => runReport(report, snapshot, actor, {
      ...reference,
      start: '2026-06-30',
      end: '2026-06-01'
    }),
    /Start date/
  );
});

test('recurringType: exact status filtering preserves cohort count', () => {
  const result = runReport(report, snapshot, actor, {
    ...reference,
    status: "ACTIVE"
  });
  assert.equal(result.filteredCount, 2);
  assert.equal(result.totals.records, 2);
});

test('recurringType: unsupported role cannot run report', () => {
  assert.throws(
    () => runReport(report, snapshot, {
      role: "USER",
      email: actor.email
    }, reference),
    /not available for this role/
  );
});
