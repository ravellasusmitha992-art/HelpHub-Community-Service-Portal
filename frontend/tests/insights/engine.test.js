import test from 'node:test';
import assert from 'node:assert/strict';
import { reports, reportsForRole } from '../../src/insights/catalog.js';
import { calculateMetric, comparePeriods, count, exportReport, normalizedFilters, runReport, scopeRows, sortRows, validateReport } from '../../src/insights/engine.js';
import { ageBand, campaignWindow, dateKey, daysBetween, elapsedHours, moneyCents, scheduleBand, taskHours } from '../../src/insights/values.js';

const admin = { role: 'ADMIN', email: 'admin@example.invalid' };
const donor = { role: 'DONOR', email: 'donor@example.invalid' };
const ngo = { role: 'NGO', email: 'ngo@example.invalid' };
const volunteer = { role: 'VOLUNTEER', email: 'volunteer@example.invalid' };
const member = { role: 'USER', email: 'member@example.invalid' };
const reference = { asOf: '2026-06-15' };

function find(id) {
  const report = reports.find(report => report.id === id);
  assert.ok(report);
  return report;
}

test('catalog has unique IDs and valid report definitions', () => {
  assert.equal(reports.length, 64);
  assert.equal(new Set(reports.map(report => report.id)).size, reports.length);
  for (const report of reports) assert.equal(validateReport(report), report);
});

test('each established role receives its own reports', () => {
  for (const actor of [admin, donor, ngo, volunteer, member]) {
    const available = reportsForRole(actor.role);
    assert.ok(available.length > 0);
    assert.ok(available.every(report => report.roles.includes(actor.role)));
  }
  assert.deepEqual(reportsForRole('NO_SUCH_ROLE'), []);
});

test('member and NGO request scoping exclude other organizations and requesters', () => {
  const data = { requests: [
    {id:1, status:'PENDING', requesterEmail:member.email},
    {id:2, status:'COMPLETED', requesterEmail:'other@example.invalid', managedByNgoEmail:ngo.email},
    {id:3, status:'PENDING', requesterEmail:'other@example.invalid', managedByNgoEmail:'different@example.invalid'},
    {id:4, status:'COMPLETED', requesterEmail:'other@example.invalid'}
  ]};
  assert.deepEqual(scopeRows('requests', data, member).map(row => row.id), [1]);
  assert.deepEqual(scopeRows('requests', data, ngo).map(row => row.id), [1,2]);
  assert.deepEqual(scopeRows('requests', data, admin).map(row => row.id), [1,2,3,4]);
  assert.deepEqual(scopeRows('requests', data, donor), []);
});

test('volunteer scope includes own tasks and unassigned opportunities only', () => {
  const data = {tasks:[
    {id:1,status:'AVAILABLE'},
    {id:2,status:'ASSIGNED',volunteerEmail:volunteer.email},
    {id:3,status:'COMPLETED',volunteerEmail:'other@example.invalid'},
    {id:4,status:'AVAILABLE',volunteerEmail:'other@example.invalid'}
  ]};
  assert.deepEqual(scopeRows('tasks', data, volunteer).map(row => row.id), [1,2]);
});

test('donor scope rejects other donors', () => {
  const data = {donations:[
    {id:1,donorEmail:donor.email},
    {id:2,donorEmail:'other@example.invalid'},
    {id:3}
  ]};
  assert.deepEqual(scopeRows('donations', data, donor).map(row => row.id), [1]);
});

test('NGO pickup scope is based on organization donation ownership', () => {
  const data = {
    donations:[{id:10,ngoEmail:ngo.email},{id:20,ngoEmail:'other@example.invalid'},{id:30}],
    pickups:[{id:1,donationId:10},{id:2,donationId:20},{id:3,donationId:30}]
  };
  assert.deepEqual(scopeRows('pickups', data, ngo).map(row => row.id), [1]);
});

test('notifications stay scoped to the recipient email', () => {
  const data = {notifications:[{id:1,recipientEmail:ngo.email},{id:2,recipientEmail:'other@example.invalid'}]};
  assert.deepEqual(scopeRows('notifications', data, ngo).map(row => row.id), [1]);
});

test('date validation rejects rollover dates and timezone-less instants', () => {
  assert.equal(dateKey('2026-02-30'), null);
  assert.equal(dateKey('2026-06-15T08:00:00'), null);
  assert.equal(dateKey('2026-06-15T01:30:00+05:30'), '2026-06-14');
  assert.throws(() => normalizedFilters({start:'2026-02-30'}), /valid start/);
  assert.throws(() => normalizedFilters({end:'2026-13-01'}), /valid end/);
});

test('calendar day age counts same UTC date as today', () => {
  assert.equal(daysBetween('2026-06-15T18:00:00Z','2026-06-15'),0);
  assert.equal(ageBand(daysBetween('2026-06-15T18:00:00Z','2026-06-15')),'Today');
  assert.equal(daysBetween('2026-06-01T09:00:00Z','2026-06-15'),14);
  assert.equal(daysBetween(null,'2026-06-15'),null);
});

test('calendar classification preserves invalid and completed cases', () => {
  assert.equal(campaignWindow({status:'ACTIVE',startDate:'2026-06-01',endDate:'2026-06-10'},'2026-06-15'),'Past end date');
  assert.equal(campaignWindow({status:'COMPLETED',startDate:'2026-06-01',endDate:'2026-06-10'},'2026-06-15'),'Completed');
  assert.equal(campaignWindow({status:'ACTIVE',startDate:'2026-06-30',endDate:'2026-06-10'},'2026-06-15'),'Date unavailable');
  assert.equal(scheduleBand('2026-06-15','2026-06-15'),'Today');
  assert.equal(scheduleBand('2026-06-14','2026-06-15'),'Overdue');
});

test('monetary validation uses integer cents and rejects malformed amounts', () => {
  assert.equal(moneyCents({donationType:'Money',amount:'10.25'}),1025);
  assert.equal(moneyCents({donationType:'Money',amount:0}),0);
  for (const amount of [null,'10,00','  ','-5','1e3',Infinity,2.345,1000000000]) {
    assert.equal(moneyCents({donationType:'Money',amount}),null);
  }
  assert.equal(moneyCents({donationType:'Food',amount:10}),null);
});

test('monetary report separates received and pending without summing in-kind rows', () => {
  const snapshot = {donations:[
    {id:1,donorEmail:donor.email,donationType:'Money',amount:5.25,status:'PENDING'},
    {id:2,donorEmail:donor.email,donationType:'Money',amount:10.75,status:'RECEIVED'},
    {id:3,donorEmail:donor.email,donationType:'Money',amount:2.15,status:'COMPLETED'},
    {id:4,donorEmail:donor.email,donationType:'Food',amount:999,status:'COMPLETED'},
    {id:5,donorEmail:donor.email,donationType:'Money',amount:null,status:'APPROVED'}
  ]};
  const result = runReport(find('donationMoneyStatus'),snapshot,donor,reference);
  assert.equal(result.totals.pendingAmount,5.25);
  assert.equal(result.totals.receivedAmount,12.9);
  assert.equal(result.totals.avgAmount,6.05);
  assert.equal(result.totals.invalidAmount,1);
});

test('task hours are derived from completed timestamps only', () => {
  assert.equal(elapsedHours('2026-06-15T10:00:00Z','2026-06-15T11:30:00Z'),1.5);
  assert.equal(elapsedHours('2026-06-15T11:30:00Z','2026-06-15T10:00:00Z'),null);
  assert.equal(taskHours({status:'ASSIGNED',startedAt:'2026-06-15T10:00:00Z',completedAt:'2026-06-15T11:00:00Z'}),null);
});

test('service-hours report distinguishes missing data from zero-hour work', () => {
  const base = {volunteerEmail:volunteer.email,status:'COMPLETED',location:'North',startedAt:'2026-06-15T10:00:00Z'};
  const snapshot = {tasks:[
    {...base,id:1,completedAt:'2026-06-15T10:00:00Z'},
    {...base,id:2,completedAt:'2026-06-15T14:00:00Z'},
    {...base,id:3,completedAt:null}
  ]};
  const result = runReport(find('taskServiceByLocation'),snapshot,volunteer,reference);
  assert.deepEqual(result.totals,{
    group:'All matching records',records:3,tracked:2,hours:4,meanHours:2,medianHours:2
  });
});

test('rate totals are computed from records, not averages of group percentages', () => {
  const snapshot = {requests:[
    {id:1,status:'COMPLETED'},{id:2,status:'PENDING'},{id:3,status:'PENDING'},{id:4,status:'PENDING'}
  ]};
  assert.equal(runReport(find('requestLifecycle'),snapshot,admin,reference).totals.completion,25);
});

test('metric zero denominator is unavailable, not misleading zero', () => {
  const result = runReport(find('requestLifecycle'),{requests:[]},admin,reference);
  assert.equal(result.totals.completion,null);
  assert.equal(calculateMetric([],count('count','Count'),reference,admin),0);
});

test('CSV escapes spreadsheet formulas and quoted names', () => {
  const snapshot={requests:[{id:1,category:'=SUM(1,2)',status:'PENDING'},{id:2,category:'Community "Food"',status:'PENDING'}]};
  const csv=exportReport(runReport(find('requestCategory'),snapshot,admin,reference));
  assert.ok(csv.includes('"\'=SUM(1,2)"'));
  assert.ok(csv.includes('"Community ""Food"""'));
});

test('period comparison does not treat absent groups as zero', () => {
  const report = find('requestCategory');
  const snapshot = {requests:[
    {id:1,category:'Food',createdAt:'2026-05-01',status:'PENDING'},
    {id:2,category:'Food',createdAt:'2026-06-01',status:'PENDING'},
    {id:3,category:'Medical',createdAt:'2026-06-01',status:'PENDING'}
  ]};
  const now = runReport(report,snapshot,admin,{...reference,start:'2026-06-01',end:'2026-06-30'});
  const previous = runReport(report,snapshot,admin,{...reference,start:'2026-05-01',end:'2026-05-31'});
  const difference=comparePeriods(now,previous);
  assert.equal(difference.find(row => row.group==='Food'&&row.metric==='Requests').difference,0);
  assert.equal(difference.find(row => row.group==='Medical'&&row.metric==='Requests').difference,null);
});

test('missing metrics remain last in ascending and descending sort', () => {
  const rows=[{group:'A',records:null},{group:'B',records:2},{group:'C',records:1}];
  assert.deepEqual(sortRows(rows,'records','asc').map(row=>row.group),['C','B','A']);
  assert.deepEqual(sortRows(rows,'records','desc').map(row=>row.group),['B','C','A']);
});
